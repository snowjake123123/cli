package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.risk.model.enums.RiskMessageKeyEnum;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import com.huake.erp.risk.model.entity.RiskEvent;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.dao.RiskCommonMapper;
import com.huake.erp.risk.dao.RiskEventMapper;
import com.huake.erp.risk.feign.RiskNotifyFeignClient;
import com.huake.erp.risk.util.RiskSensitiveMasker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 风控-通知服务
 * <p>PRD P0：命中梯次后按 handle_type 推送站内信；同一模块+梯次 5 分钟内聚合为一条，避免刷屏</p>
 * <p>注意：站内信依赖 message_template 表中对应 message_key 的模板，模板缺失时消息不会下发。
 * 三条风控模板（RISK_BROWSE_WARN_MSG / RISK_BROWSE_BLOCK_MSG / RISK_BROWSE_UNLOCK_MSG）的初始化
 * 语句见同目录 risk_message_template.sql，部署时需一并执行。</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskNotifyService {

    /**
     * 聚合窗口刷新时单批处理的最大事件数
     */
    private static final int AGGREGATE_BATCH = 500;

    /**
     * 聚合明细中最多展示的用户姓名个数
     */
    private static final int MAX_SHOW_USER = 3;

    @Resource
    private RiskCommonMapper riskCommonMapper;

    @Resource
    private RiskEventMapper riskEventMapper;

    @Resource
    private RiskNotifyFeignClient riskNotifyFeignClient;

    /**
     * 填充事件的通知快照并按需推送
     * <p>由判定引擎在事件入库前调用，仅在内存中修改事件对象，由调用方统一落库</p>
     *
     * @param event 风控事件（未落库）
     * @param item  命中的梯次明细
     * @param tier  全局梯次基线
     */
    public void fillAndPush(RiskEvent event, RiskGlobalTierItem item, RiskGlobalTier tier) {
        String channels = ObjectUtil.isNull(tier) ? null : tier.getNotifyChannels();
        event.setNotifyChannels(channels);
        if (!RiskEnums.HandleType.containsNotify(event.getHandleType())) {
            // 仅拦截不通知
            event.setNotifyStatus(RiskEnums.NotifyStatus.NONE.getValue());
            event.setAggregatedFlag(0);
            return;
        }
        List<Long> receivers = resolveReceivers(item, event.getOrgId());
        if (CollUtil.isEmpty(receivers)) {
            log.warn("风控通知无有效接收人，eventId={}, moduleId={}", event.getEventId(), event.getModuleId());
            event.setNotifyStatus(RiskEnums.NotifyStatus.NONE.getValue());
            event.setAggregatedFlag(0);
            return;
        }
        // GGXM-7458 D-13：接收人快照写入前清洗；纯数字用户 ID 保持原样，避免破坏通知路由
        event.setNotifyReceivers(RiskSensitiveMasker.maskReceiverIds(CollUtil.join(receivers, StrUtil.COMMA)));
        // 同一模块 + 梯次 5 分钟聚合窗口：抢到窗口的立即推送，其余标记为待聚合
        if (!acquireAggregateWindow(event)) {
            event.setAggregatedFlag(1);
            event.setNotifyStatus(RiskEnums.NotifyStatus.NONE.getValue());
            return;
        }
        event.setAggregatedFlag(0);
        boolean success = doPush(chooseMessageKey(event), receivers, buildSingleParams(event), event.getTenantId(),
                event.getOrgId(), parseChannels(event.getNotifyChannels()), false);
        event.setNotifyStatus(success ? RiskEnums.NotifyStatus.SUCCESS.getValue()
                : RiskEnums.NotifyStatus.FAILED.getValue());
        event.setNotifyTime(new Date());
    }

    /**
     * 推送解锁通知
     * <p>接收人 = 被解锁用户本人 + 该事件原通知接收人，并排除解锁操作人本人
     * （解锁操作人常为总经理，本身在原通知接收人列表内，不应再收到解锁通知）</p>
     *
     * @param event       风控事件（已解锁）
     * @param unlockUntil 解锁有效期
     * @param reason      解锁原因
     */
    public void notifyUnlock(RiskEvent event, Date unlockUntil, String reason) {
        Set<Long> receivers = new LinkedHashSet<>();
        if (ObjectUtil.isNotNull(event.getUserId())) {
            receivers.add(event.getUserId());
        }
        if (StrUtil.isNotBlank(event.getNotifyReceivers())) {
            receivers.addAll(StrUtil.split(event.getNotifyReceivers(), StrUtil.C_COMMA).stream()
                    .filter(StrUtil::isNotBlank)
                    .map(Long::valueOf)
                    .collect(Collectors.toList()));
        }
        // 排除解锁操作人：解锁人不应收到自己操作的解锁通知
        Long operatorId = currentUserId();
        if (ObjectUtil.isNotNull(operatorId)) {
            receivers.remove(operatorId);
        }
        if (CollUtil.isEmpty(receivers)) {
            return;
        }
        String operator = StrUtil.blankToDefault(
                RiskSensitiveMasker.maskText(currentUserName()), "系统");
        Object[] params = new Object[]{
                StrUtil.blankToDefault(RiskSensitiveMasker.maskText(event.getUserName()), StrUtil.EMPTY),
                StrUtil.blankToDefault(event.getModuleName(), StrUtil.EMPTY),
                operator,
                formatTime(unlockUntil),
                StrUtil.blankToDefault(reason, StrUtil.EMPTY)
        };
        doPush(RiskMessageKeyEnum.RISK_BROWSE_UNLOCK_MSG, new ArrayList<>(receivers), params,
                event.getTenantId(), event.getOrgId(),
                CollUtil.newHashSet(RiskEnums.NotifyChannel.STATION.getValue()), false);
    }

    /**
     * 通知事件被取消（管理员主动撤销拦截态）
     * <p>一期降级：仅记录日志，未对接独立消息模板。后续接入 RISK_BROWSE_CANCEL_MSG 后再扩展。</p>
     *
     * @param event  风控事件（已取消）
     * @param reason 取消原因
     */
    public void notifyCancel(RiskEvent event, String reason) {
        if (event == null) {
            return;
        }
        log.info("风控事件取消通知（待接入消息模板）eventId={}, userId={}, moduleId={}, reason={}",
                event.getEventId(), event.getUserId(), event.getModuleId(), reason);
    }

    /**
     * 刷新聚合窗口：把窗口期内被聚合的事件汇总为一条通知下发
     * <p>由定时任务每 5 分钟调用一次；异步推送需显式携带租户/组织</p>
     *
     * @return 本次处理的事件数
     */
    public int flushAggregated() {
        List<RiskEvent> pending = riskEventMapper.selectList(new LambdaQueryWrapper<RiskEvent>()
                .eq(RiskEvent::getAggregatedFlag, 1)
                .eq(RiskEvent::getNotifyStatus, RiskEnums.NotifyStatus.NONE.getValue())
                .orderByAsc(RiskEvent::getTriggerTime)
                .last("limit " + AGGREGATE_BATCH));
        if (CollUtil.isEmpty(pending)) {
            return 0;
        }
        // 按 组织 + 模块 + 梯次 聚合
        Map<String, List<RiskEvent>> grouped = pending.stream().collect(Collectors.groupingBy(
                e -> e.getOrgId() + StrUtil.DASHED + e.getModuleId() + StrUtil.DASHED + e.getTierItemId(),
                java.util.LinkedHashMap::new, Collectors.toList()));
        List<Long> successIds = new ArrayList<>();
        List<Long> failedIds = new ArrayList<>();
        grouped.forEach((groupKey, events) -> {
            RiskEvent first = events.get(0);
            List<Long> receivers = parseReceivers(first.getNotifyReceivers());
            if (CollUtil.isEmpty(receivers)) {
                failedIds.addAll(events.stream().map(RiskEvent::getEventId).collect(Collectors.toList()));
                return;
            }
            boolean success = doPush(chooseMessageKey(first), receivers, buildAggregateParams(events),
                    first.getTenantId(), first.getOrgId(), parseChannels(first.getNotifyChannels()), true);
            List<Long> ids = events.stream().map(RiskEvent::getEventId).collect(Collectors.toList());
            if (success) {
                successIds.addAll(ids);
            } else {
                failedIds.addAll(ids);
            }
        });
        updateNotifyStatus(successIds, RiskEnums.NotifyStatus.SUCCESS.getValue());
        updateNotifyStatus(failedIds, RiskEnums.NotifyStatus.FAILED.getValue());
        return pending.size();
    }

    /**
     * 解析梯次接收人，未配置时回落到组织默认接收人（总经理角色）
     */
    private List<Long> resolveReceivers(RiskGlobalTierItem item, Long orgId) {
        List<Long> receivers = ObjectUtil.isNull(item) ? null : parseReceivers(item.getReceiverIds());
        if (CollUtil.isNotEmpty(receivers)) {
            return receivers;
        }
        try {
            return riskCommonMapper.selectDefaultReceiverIds(orgId);
        } catch (Exception e) {
            log.warn("查询风控默认通知接收人失败，orgId={}", orgId, e);
            return CollUtil.newArrayList();
        }
    }

    /**
     * 逗号分隔接收人转 ID 集合
     */
    private List<Long> parseReceivers(String receiverIds) {
        if (StrUtil.isBlank(receiverIds)) {
            return CollUtil.newArrayList();
        }
        return StrUtil.split(receiverIds, StrUtil.C_COMMA).stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .filter(NumberPredicate::isNumeric)
                .map(Long::valueOf)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 抢占 5 分钟聚合窗口
     *
     * @return true-抢到窗口需立即推送 false-窗口已被占用，转聚合
     */
    private boolean acquireAggregateWindow(RiskEvent event) {
        try {
            String key = RiskRedisKeyEnum.RISK_NOTIFY_AGGREGATE.getRealKey(event.getTenantId(), event.getOrgId(),
                    event.getModuleId(), event.getTierItemId());
            Boolean acquired = RedisUtil.strSetIfAbsent(key, event.getEventId(),
                    RiskRedisKeyEnum.RISK_NOTIFY_AGGREGATE.getExpire());
            return Boolean.TRUE.equals(acquired);
        } catch (Exception e) {
            // Redis 不可用时不做聚合，直接推送，保证告警不丢
            log.warn("风控通知聚合窗口获取失败，降级为直接推送，eventId={}", event.getEventId(), e);
            return true;
        }
    }

    /**
     * 按事件状态选择消息模板
     */
    private RiskMessageKeyEnum chooseMessageKey(RiskEvent event) {
        return RiskEnums.HandleType.containsBlock(event.getHandleType())
                ? RiskMessageKeyEnum.RISK_BROWSE_BLOCK_MSG
                : RiskMessageKeyEnum.RISK_BROWSE_WARN_MSG;
    }

    /**
     * 单条通知占位参数
     * <p>{0}用户 {1}部门 {2}模块 {3}浏览量 {4}阈值 {5}梯次 {6}时间</p>
     */
    private Object[] buildSingleParams(RiskEvent event) {
        return new Object[]{
                StrUtil.blankToDefault(RiskSensitiveMasker.maskText(event.getUserName()), StrUtil.EMPTY),
                StrUtil.blankToDefault(event.getDeptName(), "未分配部门"),
                StrUtil.blankToDefault(event.getModuleName(), StrUtil.EMPTY),
                ObjectUtil.defaultIfNull(event.getHitCount(), 0),
                ObjectUtil.defaultIfNull(event.getActualThreshold(), 0),
                StrUtil.blankToDefault(event.getTierName(), StrUtil.EMPTY),
                RiskEnums.HandleType.containsBlock(event.getHandleType())
                        ? formatTime(event.getLockUntil())
                        : formatTime(event.getTriggerTime())
        };
    }

    /**
     * 聚合通知占位参数：用户位替换为「张三等 N 人」
     */
    private Object[] buildAggregateParams(List<RiskEvent> events) {
        RiskEvent first = events.get(0);
        List<String> names = events.stream()
                .map(RiskEvent::getUserName)
                .filter(StrUtil::isNotBlank)
                .map(RiskSensitiveMasker::maskText)
                .distinct()
                .collect(Collectors.toList());
        String userDesc = names.size() <= MAX_SHOW_USER
                ? CollUtil.join(names, StrUtil.COMMA)
                : StrUtil.format("{}等{}人", CollUtil.join(names.subList(0, MAX_SHOW_USER), StrUtil.COMMA),
                names.size());
        int maxCount = events.stream().map(e -> ObjectUtil.defaultIfNull(e.getHitCount(), 0))
                .max(Integer::compareTo).orElse(0);
        return new Object[]{
                userDesc,
                StrUtil.blankToDefault(first.getDeptName(), "多个部门"),
                StrUtil.blankToDefault(first.getModuleName(), StrUtil.EMPTY),
                maxCount,
                ObjectUtil.defaultIfNull(first.getActualThreshold(), 0),
                StrUtil.blankToDefault(first.getTierName(), StrUtil.EMPTY),
                formatTime(new Date())
        };
    }

    /**
     * 统一推送入口，异常不外抛
     *
     * @param channels 通知渠道（STATION/EMAIL）；为空默认站内信
     * @param async    true-定时任务场景，需显式携带租户/组织
     * @return 是否至少一个渠道推送成功
     */
    private boolean doPush(RiskMessageKeyEnum messageKey, List<Long> receivers, Object[] params,
                           Long tenantId, Long orgId, Set<String> channels, boolean async) {
        if (CollUtil.isEmpty(receivers)) {
            return false;
        }
        Set<String> chs = CollUtil.isNotEmpty(channels)
                ? channels : CollUtil.newHashSet(RiskEnums.NotifyChannel.STATION.getValue());
        boolean anySuccess = false;
        if (chs.contains(RiskEnums.NotifyChannel.STATION.getValue())) {
            anySuccess = pushStation(messageKey, receivers, params, tenantId, orgId);
        }
        if (chs.contains(RiskEnums.NotifyChannel.EMAIL.getValue())) {
            boolean mailOk = pushMail(messageKey, receivers, params, tenantId, orgId);
            anySuccess = anySuccess || mailOk;
        }
        return anySuccess;
    }

    /**
     * 通过主服务 message-service 推送站内信（/message/pushMessage）
     */
    private boolean pushStation(RiskMessageKeyEnum messageKey, List<Long> receivers,
                                Object[] params, Long tenantId, Long orgId) {
        if (ObjectUtil.hasNull(tenantId, orgId)) {
            log.warn("风控站内信缺少租户/组织，跳过推送。msgKey={}", messageKey.getMsgKey());
            return false;
        }
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("toIds", receivers);
            body.put("tenantId", tenantId);
            body.put("orgId", orgId);
            body.put("pushType", 0);
            body.put("isPersistence", Boolean.TRUE);
            Map<String, Object> bodyParam = new HashMap<>();
            bodyParam.put("contentParams", params);
            body.put("bodyParam", bodyParam);
            BaseResult<Void> result = riskNotifyFeignClient.pushMessage(
                    SecurityCons.FEIGN_REQUEST_VALUE,
                    encodeFeignUser(buildFeignUser(tenantId, orgId)),
                    SecurityCons.AUTHORIZATION_VALUE,
                    messageKey.getMsgKey(),
                    body);
            if (result == null || !result.isSuccess()) {
                log.warn("风控站内信推送未成功，msgKey={}, receivers={}, tenantId={}, orgId={}, result={}",
                        messageKey.getMsgKey(), receivers, tenantId, orgId, result);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("风控站内信推送异常，msgKey={}, receivers={}, tenantId={}, orgId={}",
                    messageKey.getMsgKey(), receivers, tenantId, orgId, e);
            return false;
        }
    }

    /**
     * 通过主服务发信接口发送风控通知邮件（/edm/risk/notify/mail）
     * <p>收件人邮箱由接收人ID查询 sys_user 得到；无邮箱或发送失败返回 false</p>
     */
    private boolean pushMail(RiskMessageKeyEnum messageKey, List<Long> receivers,
                             Object[] params, Long tenantId, Long orgId) {
        if (CollUtil.isEmpty(receivers)) {
            return false;
        }
        try {
            List<String> emails = riskCommonMapper.selectUserEmails(receivers);
            if (CollUtil.isEmpty(emails)) {
                log.warn("[risk][邮件] 接收人无可用邮箱，未发送。msgKey={}, receivers={}", messageKey.getMsgKey(), receivers);
                return false;
            }
            Map<String, Object> body = new HashMap<>();
            body.put("toEmails", emails);
            body.put("subject", messageKey.getMsgTitle());
            body.put("content", buildMailContent(messageKey, params));
            BaseResult<Boolean> result = riskNotifyFeignClient.sendMail(
                    SecurityCons.FEIGN_REQUEST_VALUE,
                    encodeFeignUser(buildFeignUser(tenantId, orgId)),
                    SecurityCons.AUTHORIZATION_VALUE,
                    body);
            if (result == null || !Boolean.TRUE.equals(result.getData())) {
                log.warn("风控通知邮件推送未成功，msgKey={}, emails={}, result={}", messageKey.getMsgKey(), emails, result);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("风控通知邮件推送异常，msgKey={}, receivers={}", messageKey.getMsgKey(), receivers, e);
            return false;
        }
    }

    /**
     * 拼装邮件正文（占位参数顺序与模板一致）
     */
    private String buildMailContent(RiskMessageKeyEnum messageKey, Object[] params) {
        List<String> parts = new ArrayList<>();
        if (params != null) {
            for (Object o : params) {
                parts.add(o == null ? "" : String.valueOf(o));
            }
        }
        String joined = CollUtil.join(parts, " | ");
        return "【" + messageKey.getMsgTitle() + "】" + joined;
    }

    /**
     * 构造 Feign 内部调用所需用户信息（用于主服务 FeignAuthenticationFilter 解析）
     */
    private SecurityCurrentUser buildFeignUser(Long tenantId, Long orgId) {
        SecurityCurrentUser user = new SecurityCurrentUser();
        user.setUserId(CommonConstants.SYSTEM_BY);
        user.setRealName("风控系统");
        user.setOrgId(orgId);
        user.setTenantId(tenantId);
        return user;
    }

    /**
     * 序列化用户信息并 Base64 编码为 SecurityCurrentUser 请求头
     */
    private String encodeFeignUser(SecurityCurrentUser user) throws Exception {
        String json = new ObjectMapper().writeValueAsString(user);
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 解析逗号分隔的通知渠道集合，空串返回空集
     */
    private Set<String> parseChannels(String channels) {
        if (StrUtil.isBlank(channels)) {
            return CollUtil.newHashSet();
        }
        return StrUtil.split(channels, StrUtil.C_COMMA).stream()
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
    }

    /**
     * 批量回写通知状态
     */
    private void updateNotifyStatus(List<Long> eventIds, String notifyStatus) {
        if (CollUtil.isEmpty(eventIds)) {
            return;
        }
        riskEventMapper.update(null, new LambdaUpdateWrapper<RiskEvent>()
                .in(RiskEvent::getEventId, eventIds)
                .set(RiskEvent::getNotifyStatus, notifyStatus)
                .set(RiskEvent::getNotifyTime, new Date()));
    }

    /**
     * 当前操作人姓名
     */
    private String currentUserName() {
        try {
            return Objects.requireNonNull(SecurityUtil.getSimpleUser()).getRealName();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 当前操作人用户ID（解锁人等，用于排除通知接收人）
     */
    private Long currentUserId() {
        try {
            return SecurityUtil.getCurrentUserId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 时间格式化
     */
    private String formatTime(Date date) {
        return ObjectUtil.isNull(date) ? StrUtil.EMPTY : DateUtil.format(date, DatePattern.NORM_DATETIME_MINUTE_PATTERN);
    }

    /**
     * 简单数字判断，避免脏数据导致 NumberFormatException
     */
    private static final class NumberPredicate {
        private NumberPredicate() {
        }

        static boolean isNumeric(String value) {
            if (StrUtil.isBlank(value)) {
                return false;
            }
            for (int i = 0; i < value.length(); i++) {
                if (!Character.isDigit(value.charAt(i))) {
                    return false;
                }
            }
            return true;
        }
    }

}
