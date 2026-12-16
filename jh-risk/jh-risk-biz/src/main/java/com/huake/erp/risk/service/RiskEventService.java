package com.huake.erp.risk.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.risk.util.RiskSensitiveMasker;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.risk.model.entity.RiskBrowseStat;
import com.huake.erp.risk.model.entity.RiskEvent;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import com.huake.erp.risk.model.entity.RiskUnlockLog;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskEventReqVo;
import com.huake.erp.risk.model.vo.req.RiskUnlockReqVo;
import com.huake.erp.risk.model.vo.resp.RiskEventRespVo;
import com.huake.erp.risk.model.vo.resp.RiskUnlockLogRespVo;
import com.huake.erp.risk.dao.RiskBrowseStatMapper;
import com.huake.erp.risk.dao.RiskEventMapper;
import com.huake.erp.risk.dao.RiskUnlockLogMapper;
import com.huake.erp.risk.dao.RiskCommonMapper;
import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import com.huake.erp.risk.model.entity.RiskModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 风控-风控事件与解锁服务
 * <p>PRD P0：拦截中的事件支持模块级临时解锁（1小时/4小时/今日），解锁后计数归零、梯次可重新触发；
 * 锁定到期由定时任务自动解锁</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskEventService extends ServiceImpl<RiskEventMapper, RiskEvent> {

    /**
     * 原因最少字数（不限制下限，允许 1 字起）
     */
    private static final int REASON_MIN = 0;
    /**
     * 解锁原因最大长度
     */
    private static final int REASON_MAX = 200;
    /**
     * 自动解锁单批处理条数
     */
    private static final int AUTO_UNLOCK_BATCH = 500;
    /**
     * 一分钟毫秒数
     */
    private static final long ONE_MINUTE_MILLIS = 60 * 1000L;

    /**
     * 动态漏斗选项支持的字段白名单（姓名/所属部门/受控模块）
     */
    private static final Set<String> SUPPORTED_FILTER_FIELDS = Set.of("userName", "deptName", "moduleName");

    @Resource
    private RiskUnlockLogMapper riskUnlockLogMapper;

    @Resource
    private RiskBrowseStatMapper riskBrowseStatMapper;

    @Resource
    private RiskGlobalTierService riskGlobalTierService;

    @Resource
    private RiskAuditLogService riskAuditLogService;

    @Resource
    private RiskNotifyService riskNotifyService;

    @Resource
    private RiskCommonMapper riskCommonMapper;

    /**
     * 风控事件分页查询
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<RiskEventRespVo>> pageEvent(RiskEventReqVo reqVo) {
        // 组织隔离：事件列表仅查询当前登录组织的事件
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        // 处理日期范围：纯日期格式的 endTime 补齐到 23:59:59，保证当日所有数据都能被命中
        // 否则 endTime=2026-09-01 会被解析为 2026-09-01 00:00:00，当日下午数据被排除
        String endTime = reqVo.getEndTime();
        if (StrUtil.isNotBlank(endTime) && endTime.length() == 10) {
            try {
                Date date = DateUtil.parse(endTime);
                Date endOfDay = DateUtil.endOfDay(date);
                reqVo.setEndTime(DateUtil.format(endOfDay, "yyyy-MM-dd HH:mm:ss"));
            } catch (Exception ignore) {
                // 解析失败保持原样，不影响查询
            }
        }
        Page<RiskEventRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<RiskEventRespVo> result = baseMapper.selectEventPage(page, reqVo);
        fillDynamicField(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 事件字段去重值列表（姓名/所属部门/受控模块动态漏斗选项，分页+关键字）
     *
     * @param field    userName-姓名 deptName-所属部门 moduleName-受控模块
     * @param keyword  关键字模糊过滤
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return records-值列表 total-总数
     */
    public BaseResult<Map<String, Object>> filterOptions(String field, String keyword, Integer pageNum, Integer pageSize) {
        String f = StrUtil.isBlank(field) ? "" : field.trim();
        if (!SUPPORTED_FILTER_FIELDS.contains(f)) {
            return BaseResult.ofSuccess(new HashMap<>());
        }
        int page = ObjectUtil.defaultIfNull(pageNum, 1);
        int size = ObjectUtil.defaultIfNull(pageSize, 10);
        page = Math.max(page, 1);
        size = Math.min(Math.max(size, 1), 100);
        String kw = StrUtil.isBlank(keyword) ? null : keyword.trim();
        Long orgId = SecurityUtil.getCurrentOrgId();
        List<String> records = baseMapper.selectFilterOptions(f, kw, (page - 1) * size, size, orgId);
        int total = baseMapper.countFilterOptions(f, kw, orgId);
        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", total);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 风控事件详情（含历史解锁记录）
     *
     * @param eventId 事件ID
     * @return 事件详情
     */
    public BaseResult<RiskEventRespVo> detail(Long eventId) {
        RiskEvent event = baseMapper.selectById(eventId);
        if (Objects.isNull(event)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_NOT_EXIST);
        }
        // 组织隔离：详情仅允许操作本组织事件
        Long orgId = SecurityUtil.getCurrentOrgId();
        if (Objects.nonNull(orgId) && Objects.nonNull(event.getOrgId()) && !Objects.equals(orgId, event.getOrgId())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_NOT_EXIST);
        }
        RiskEventRespVo respVo = new RiskEventRespVo();
        BeanUtil.copyProperties(event, respVo);
        List<RiskUnlockLogRespVo> logs = riskUnlockLogMapper.selectByEventIds(List.of(eventId));
        respVo.setUnlockLogs(logs);
        fillDynamicField(List.of(respVo));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 模块级临时解锁
     * <p>SETNX 互斥防重复解锁；解锁后清空拦截状态、当日计数与梯次命中标记</p>
     *
     * @param reqVo 解锁参数
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> unlock(RiskUnlockReqVo reqVo) {
        String reason = ObjectUtil.defaultIfNull(reqVo.getReason(), "").trim();
        if (reason.length() < REASON_MIN || reason.length() > REASON_MAX) {
            return BaseResult.ofFail(RiskErrorCode.RISK_UNLOCK_REASON_INVALID);
        }
        RiskEnums.UnlockDuration duration = RiskEnums.UnlockDuration.of(reqVo.getUnlockDuration());
        if (!duration.getValue().equals(reqVo.getUnlockDuration())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_UNLOCK_DURATION_INVALID);
        }
        RiskEvent event = baseMapper.selectById(reqVo.getEventId());
        if (Objects.isNull(event)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_NOT_EXIST);
        }
        // 组织隔离：仅允许解锁本组织事件
        Long orgId = SecurityUtil.getCurrentOrgId();
        if (Objects.nonNull(orgId) && Objects.nonNull(event.getOrgId()) && !Objects.equals(orgId, event.getOrgId())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_NOT_EXIST);
        }
        if (!RiskEnums.EventStatus.BLOCKED.getValue().equals(event.getStatus())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_NOT_BLOCKED);
        }
        // 同一用户+模块的解锁互斥，避免并发重复解锁
        String lockKey = RiskRedisKeyEnum.RISK_UNLOCK_LOCK.getRealKey(event.getTenantId(), event.getOrgId(),
                event.getUserId(), event.getModuleId());
        Boolean locked = RedisUtil.strSetIfAbsent(lockKey, SecurityUtil.getCurrentUserId(),
                (long) RiskRedisKeyEnum.RISK_UNLOCK_LOCK.getExpire());
        if (!Boolean.TRUE.equals(locked)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_UNLOCK_BUSY);
        }
        try {
            Date now = new Date();
            Date unlockUntil = calcUnlockUntil(duration, now);
            SimpleUserInfo operator = SecurityUtil.getSimpleUser();
            // 事件置为已解锁
            RiskEvent update = new RiskEvent();
            update.setEventId(event.getEventId());
            update.setStatus(RiskEnums.EventStatus.UNLOCKED.getValue());
            update.setLockUntil(unlockUntil);
            baseMapper.updateById(update);
            // 解锁记录
            RiskUnlockLog unlockLog = new RiskUnlockLog();
            unlockLog.setUnlockId(IdWorker.getId());
            unlockLog.setEventId(event.getEventId());
            unlockLog.setUserId(event.getUserId());
            unlockLog.setModuleId(event.getModuleId());
            unlockLog.setUnlockType(RiskEnums.UnlockType.MANUAL.getValue());
            unlockLog.setUnlockDuration(duration.getValue());
            unlockLog.setUnlockUntil(unlockUntil);
            unlockLog.setReason(reason);
            unlockLog.setOperatorId(Objects.isNull(operator) ? null : operator.getUserId());
            unlockLog.setOperatorName(Objects.isNull(operator) ? null
                    : RiskSensitiveMasker.maskText(operator.getRealName()));
            unlockLog.setOrgId(event.getOrgId());
            riskUnlockLogMapper.insert(unlockLog);
            // 清理缓存态：拦截状态 + 当日计数 + 梯次命中标记
            clearBlockCache(event, true);
            // 安全期窗口：仅在解锁时长 > 0（有安全期）时写入，期间对该模块直接放行；
            // 时长为 NONE（无安全期）时不写窗口，解锁后立即恢复计数判定，等价使用量页面临时解锁
            if (unlockUntil.after(now)) {
                long windowSeconds = Math.max((unlockUntil.getTime() - System.currentTimeMillis()) / 1000L, 1L);
                try {
                    RedisUtil.strSet(RiskRedisKeyEnum.RISK_UNLOCK_WINDOW.getRealKey(event.getTenantId(), event.getOrgId(),
                            event.getUserId(), event.getModuleId()), unlockUntil.getTime(), windowSeconds);
                } catch (Exception e) {
                    log.warn("写入风控临时解锁窗口失败，eventId={}", event.getEventId(), e);
                }
            }
            // 降级链路计数同步归零
            resetDbCount(event);
            riskAuditLogService.record(RiskEnums.AuditAction.UNLOCK, RiskEnums.AuditTarget.EVENT,
                    event.getEventId(), event, unlockLog);
            // 解锁通知：被解锁用户本人 + 原告警接收人
            riskNotifyService.notifyUnlock(event, unlockUntil, reason);
            return BaseResult.ofSuccess(1);
        } finally {
            RedisUtil.delete(lockKey);
        }
    }

    /**
     * 自动解锁到期事件（定时任务调用，跨租户执行）
     *
     * @return 处理条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int autoUnlockExpired() {
        Date now = new Date();
        List<RiskEvent> events = baseMapper.selectExpiredBlockedEvents(now, AUTO_UNLOCK_BATCH);
        if (CollUtil.isEmpty(events)) {
            return 0;
        }
        List<Long> eventIds = events.stream().map(RiskEvent::getEventId).collect(Collectors.toList());
        int rows = baseMapper.batchAutoUnlock(eventIds, null);
        List<RiskUnlockLog> logs = new ArrayList<>(events.size());
        for (RiskEvent event : events) {
            clearBlockCache(event, false);
            resetDbCount(event);
            RiskUnlockLog unlockLog = new RiskUnlockLog();
            unlockLog.setUnlockId(IdWorker.getId());
            unlockLog.setEventId(event.getEventId());
            unlockLog.setUserId(event.getUserId());
            unlockLog.setModuleId(event.getModuleId());
            unlockLog.setUnlockType(RiskEnums.UnlockType.AUTO.getValue());
            unlockLog.setUnlockUntil(now);
            unlockLog.setReason("锁定到期系统自动解锁");
            unlockLog.setOrgId(event.getOrgId());
            unlockLog.setTenantId(event.getTenantId());
            logs.add(unlockLog);
        }
        logs.forEach(riskUnlockLogMapper::insert);
        log.info("风控事件自动解锁完成，处理条数：{}", rows);
        return rows;
    }

    /**
     * 查询用户在指定模块当前是否仍处于拦截中（降级链路使用）
     *
     * @param userId   用户ID
     * @param moduleId 模块ID
     * @return 拦截中的事件，无则返回 null
     */
    public RiskEvent selectBlockingEvent(Long userId, Long moduleId) {
        return baseMapper.selectBlockingEvent(userId, moduleId, new Date());
    }

    /**
     * 计算解锁到期时间
     */
    private Date calcUnlockUntil(RiskEnums.UnlockDuration duration, Date now) {
        if (RiskEnums.UnlockDuration.TODAY == duration) {
            return DateUtil.endOfDay(now);
        }
        return DateUtil.offsetSecond(now, duration.getSeconds().intValue());
    }

    /**
     * 清理拦截缓存
     * <p>模块级拦截缓存删除后，同步重建/删除用户级全局拦截缓存：
     * 若该用户还有其他模块拦截中，则用户级全局拦截保留到剩余拦截中最晚的到期时间；
     * 否则删除用户级全局拦截，解除全站拦截</p>
     *
     * @param event        事件
     * @param clearAllTier 是否清理全部梯次命中标记（手动解锁场景）
     */
    private void clearBlockCache(RiskEvent event, boolean clearAllTier) {
        try {
            Long tenantId = event.getTenantId();
            Long orgId = event.getOrgId();
            String today = DateUtil.format(new Date(), "yyyyMMdd");
            RedisUtil.delete(RiskRedisKeyEnum.RISK_BLOCK_STATUS.getRealKey(tenantId, orgId,
                    event.getUserId(), event.getModuleId()));
            RedisUtil.delete(RiskRedisKeyEnum.RISK_BROWSE_COUNT.getRealKey(tenantId, orgId,
                    event.getUserId(), event.getModuleId(), today));
            // 解锁时清零当日已访问资源指纹：浏览计数归零后若指纹仍在，解锁后重新打开同一客户/单据
            // 会被 markFirstVisit 判定为「重复访问」而短路不计数，导致解锁后的使用量无法重新累计
            RedisUtil.delete(RiskRedisKeyEnum.RISK_BROWSE_RESOURCE.getRealKey(tenantId, orgId,
                    event.getUserId(), event.getModuleId(), today));
            // 解锁时清零挑战计数：人机验证计数 key 的 TTL 只有窗口期（秒级），若不清理会残留触发时的计数值，
            // 解锁后再访问会因残留计数立刻再次弹验证窗；清零后验证从新窗口开始累计
            RedisUtil.delete(RiskRedisKeyEnum.RISK_CHALLENGE_COUNT.getRealKey(tenantId, orgId,
                    event.getUserId(), event.getModuleId()));
            List<Long> tierItemIds = new ArrayList<>();
            if (clearAllTier) {
                RiskGlobalTier tier = riskGlobalTierService.loadEnabledTier();
                if (Objects.nonNull(tier) && CollUtil.isNotEmpty(tier.getItems())) {
                    tierItemIds = tier.getItems().stream().map(RiskGlobalTierItem::getItemId)
                            .collect(Collectors.toList());
                }
            }
            if (CollUtil.isEmpty(tierItemIds) && Objects.nonNull(event.getTierItemId())) {
                tierItemIds = List.of(event.getTierItemId());
            }
            tierItemIds.forEach(itemId -> {
                RedisUtil.delete(RiskRedisKeyEnum.RISK_TIER_HIT.getRealKey(tenantId, orgId,
                        event.getUserId(), event.getModuleId(), itemId, today));
                // 解锁时同步清掉该模块+梯次的通知聚合窗口（TTL 5 分钟）：若不清理，解锁后新一轮触发的
                // 事件会撞上上一轮占用的聚合窗口，被标记为「待聚合」不立即推送，
                // 表现为「手动解锁后第二次触发没消息通知」；清掉后新一轮触发立即推送
                RedisUtil.delete(RiskRedisKeyEnum.RISK_NOTIFY_AGGREGATE.getRealKey(tenantId, orgId,
                        event.getModuleId(), itemId));
            });
            // 重建/删除用户级全局拦截缓存
            refreshUserBlockCache(tenantId, orgId, event.getUserId());
        } catch (Exception e) {
            log.warn("清理风控拦截缓存失败，eventId：{}", event.getEventId(), e);
        }
    }

    /**
     * 重建或删除用户级全局拦截缓存
     * <p>解锁/自动解锁后调用：查该用户是否仍有拦截中的事件，
     * 有则把用户级全局拦截缓存重建为剩余拦截中最晚的到期时间（保证全站拦截不因部分模块解锁而提前解除），
     * 无则删除用户级全局拦截缓存（解除全站拦截）</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param userId   用户ID
     */
    private void refreshUserBlockCache(Long tenantId, Long orgId, Long userId) {
        try {
            String userKey = RiskRedisKeyEnum.RISK_USER_BLOCK_STATUS.getRealKey(tenantId, orgId, userId);
            Date remainUntil = baseMapper.selectLatestUserLockUntil(userId, new Date());
            if (Objects.isNull(remainUntil)) {
                RedisUtil.delete(userKey);
                return;
            }
            long seconds = Math.max((remainUntil.getTime() - System.currentTimeMillis()) / 1000L, 1L);
            RedisUtil.strSet(userKey, remainUntil.getTime(), seconds);
        } catch (Exception e) {
            log.warn("重建用户级全局拦截缓存失败，userId={}", userId, e);
        }
    }

    /**
     * 降级链路计数归零并清除锁定标记
     */
    private void resetDbCount(RiskEvent event) {
        try {
            Date today = DateUtil.beginOfDay(new Date());
            List<RiskBrowseStat> stats = riskBrowseStatMapper.selectByDate(today,
                    List.of(event.getUserId()), List.of(event.getModuleId()));
            if (CollUtil.isEmpty(stats)) {
                return;
            }
            for (RiskBrowseStat stat : stats) {
                RiskBrowseStat update = new RiskBrowseStat();
                update.setStatId(stat.getStatId());
                update.setBrowseCount(0);
                riskBrowseStatMapper.updateById(update);
                riskBrowseStatMapper.update(null, new LambdaUpdateWrapper<RiskBrowseStat>()
                        .set(RiskBrowseStat::getLockedUntil, null)
                        .eq(RiskBrowseStat::getStatId, stat.getStatId()));
            }
        } catch (Exception e) {
            log.warn("重置风控降级计数失败，eventId：{}", event.getEventId(), e);
        }
    }

    /**
     * 填充可解锁标识与剩余锁定分钟数
     */
    private void fillDynamicField(List<RiskEventRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Date now = new Date();
        List<Long> eventIds = records.stream().map(RiskEventRespVo::getEventId).collect(Collectors.toList());
        Map<Long, List<RiskUnlockLogRespVo>> logMap = riskUnlockLogMapper.selectByEventIds(eventIds).stream()
                .collect(Collectors.groupingBy(RiskUnlockLog::getEventId));
        for (RiskEventRespVo record : records) {
            boolean blocked = RiskEnums.EventStatus.BLOCKED.getValue().equals(record.getStatus());
            boolean expired = Objects.nonNull(record.getLockUntil()) && record.getLockUntil().before(now);
            record.setUnlockable(blocked && !expired);
            if (Objects.nonNull(record.getLockUntil())) {
                record.setRemainMinutes((record.getLockUntil().getTime() - now.getTime()) / ONE_MINUTE_MILLIS);
            }
            if (CollUtil.isEmpty(record.getUnlockLogs())) {
                record.setUnlockLogs(logMap.get(record.getEventId()));
            }
        }
    }

    /**
     * 统计当前拦截中的事件数（概览用）
     *
     * @return 拦截中事件数
     */
    public long countBlocking() {
        return baseMapper.selectCount(new LambdaQueryWrapper<RiskEvent>()
                .eq(RiskEvent::getStatus, RiskEnums.EventStatus.BLOCKED.getValue()));
    }

    /**
     * 创建人机交互验证待验证事件（matchChallenge 命中时调用）
     * <p>当天同 user+module 仅会保留一条 PENDING_CHALLENGE 事件（已有则跳过，避免重复造事件）；
     * 同时把已有的过期 PENDING 一起关掉，避免堆积。</p>
     *
     * @param user   用户
     * @param module 受控模块
     * @param rule   命中的验证规则
     * @return 新创建的事件ID；已存在 PENDING 时返回已有事件ID；失败返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createPendingChallengeEvent(SimpleUserInfo user, RiskModule module, RiskCaptchaRule rule) {
        if (Objects.isNull(user) || Objects.isNull(module) || Objects.isNull(rule)) {
            return null;
        }
        Date now = new Date();
        Date todayStart = DateUtil.beginOfDay(now);
        try {
            // 当天已有 PENDING_CHALLENGE 事件则不重复创建
            RiskEvent exist = baseMapper.selectOne(new LambdaQueryWrapper<RiskEvent>()
                    .eq(RiskEvent::getUserId, user.getUserId())
                    .eq(RiskEvent::getModuleId, module.getModuleId())
                    .eq(RiskEvent::getStatus, RiskEnums.EventStatus.PENDING_CHALLENGE.getValue())
                    .ge(RiskEvent::getTriggerTime, todayStart)
                    .orderByDesc(RiskEvent::getEventId)
                    .last("limit 1"));
            if (Objects.nonNull(exist)) {
                return exist.getEventId();
            }
            RiskEvent event = new RiskEvent();
            event.setEventId(IdWorker.getId());
            event.setUserId(user.getUserId());
            // GGXM-7458 D-13：姓名混入手机号/邮箱时先清洗再入库
            String safeUserName = RiskSensitiveMasker.maskText(user.getRealName());
            event.setUserName(safeUserName);
            event.setUserNo(user.getUserNo());
            // 内联部门快照（避免依赖 RiskCheckService.fillDept 私有方法）
            try {
                Map<String, Object> dept = riskCommonMapper.selectUserDept(user.getUserId());
                if (CollUtil.isNotEmpty(dept)) {
                    Object deptId = dept.get("deptId");
                    if (ObjectUtil.isNotNull(deptId)) {
                        event.setDeptId(Long.valueOf(String.valueOf(deptId)));
                    }
                    Object deptName = dept.get("deptName");
                    if (ObjectUtil.isNotNull(deptName)) {
                        event.setDeptName(String.valueOf(deptName));
                    }
                }
            } catch (Exception e) {
                log.warn("填充部门快照失败 userId={}", user.getUserId(), e);
            }
            event.setModuleId(module.getModuleId());
            event.setModuleName(module.getModuleName());
            // tier_name 用 CAPTCHA:{type} 编码 challengeType，Mapper SQL 中拆出作为 challengeType 字段
            event.setTierName("CAPTCHA:" + ObjectUtil.defaultIfNull(rule.getChallengeType(), ""));
            event.setHandleType(RiskEnums.HandleType.NOTIFY_ONLY.getValue());
            event.setStatus(RiskEnums.EventStatus.PENDING_CHALLENGE.getValue());
            event.setEffectiveLimit(module.getDefaultLimit());
            event.setTriggerTime(now);
            event.setOrgId(user.getOrgId());
            event.setTenantId(user.getTenantId());
            event.setCreateBy(user.getUserId());
            event.setCreateName(safeUserName);
            event.setUpdateBy(user.getUserId());
            event.setDeleteFlag(0);
            baseMapper.insert(event);
            return event.getEventId();
        } catch (Exception e) {
            log.error("创建人机交互验证待验证事件失败，userId={}, moduleId={}", user.getUserId(), module.getModuleId(), e);
            return null;
        }
    }

    /**
     * 人机交互验证通过回调（verify 接口调用）
     * <p>查当天同 user+module 最新一条 PENDING_CHALLENGE 事件，改为 CHALLENGE_PASSED；找不到则返回 false</p>
     *
     * @param user     用户
     * @param moduleId 模块ID
     * @return true-找到了 PENDING 事件并更新
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean markChallengePassed(SimpleUserInfo user, Long moduleId) {
        if (Objects.isNull(user) || Objects.isNull(moduleId)) {
            return false;
        }
        Date todayStart = DateUtil.beginOfDay(new Date());
        RiskEvent pending = baseMapper.selectOne(new LambdaQueryWrapper<RiskEvent>()
                .eq(RiskEvent::getUserId, user.getUserId())
                .eq(RiskEvent::getModuleId, moduleId)
                .eq(RiskEvent::getStatus, RiskEnums.EventStatus.PENDING_CHALLENGE.getValue())
                .ge(RiskEvent::getTriggerTime, todayStart)
                .orderByDesc(RiskEvent::getEventId)
                .last("limit 1"));
        if (Objects.isNull(pending)) {
            return false;
        }
        RiskEvent update = new RiskEvent();
        update.setEventId(pending.getEventId());
        update.setStatus(RiskEnums.EventStatus.CHALLENGE_PASSED.getValue());
        update.setUpdateBy(user.getUserId());
        baseMapper.updateById(update);
        return true;
    }

    /**
     * 管理员主动取消事件（撤销拦截态，事件留痕）
     * <p>仅 BLOCKED 状态可取消；取消时清除 Redis 拦截状态、当日计数与对应梯次命中标记</p>
     *
     * @param eventId 事件ID
     * @param reason  取消原因（10-200 字）
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> cancelEvent(Long eventId, String reason) {
        String trimmed = ObjectUtil.defaultIfNull(reason, "").trim();
        if (trimmed.length() < REASON_MIN || trimmed.length() > REASON_MAX) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_CANCEL_REASON_INVALID);
        }
        RiskEvent event = baseMapper.selectById(eventId);
        if (Objects.isNull(event)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_NOT_EXIST);
        }
        if (!RiskEnums.EventStatus.BLOCKED.getValue().equals(event.getStatus())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_EVENT_CANCEL_FORBIDDEN);
        }
        SimpleUserInfo operator = SecurityUtil.getSimpleUser();
        RiskEvent update = new RiskEvent();
        update.setEventId(eventId);
        update.setStatus(RiskEnums.EventStatus.CANCELLED.getValue());
        update.setUpdateBy(Objects.isNull(operator) ? null : operator.getUserId());
        int rows = baseMapper.updateById(update);
        // 清理拦截缓存（不复写解锁日志）
        clearBlockCache(event, false);
        resetDbCount(event);
        // 写审计日志（after=reason 作为备注）
        riskAuditLogService.record(RiskEnums.AuditAction.UNLOCK, RiskEnums.AuditTarget.EVENT,
                eventId, event, "CANCELLED: " + trimmed);
        // 通知当事人与原通知接收人：取消成功
        try {
            riskNotifyService.notifyCancel(event, trimmed);
        } catch (Exception e) {
            log.warn("取消事件通知发送失败，eventId={}", eventId, e);
        }
        return BaseResult.ofSuccess(rows);
    }

}
