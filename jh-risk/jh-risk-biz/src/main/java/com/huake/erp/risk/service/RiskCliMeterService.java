package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.enums.RiskCliMetricEnum;
import com.huake.erp.risk.model.enums.RiskCliReasonEnum;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.vo.req.RiskCliMeterReqVo;
import com.huake.erp.risk.model.vo.resp.RiskCliMeterRespVo;
import com.huake.erp.risk.model.vo.resp.RiskCheckResultVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * CLI/Agent 渠道风控计量编排（GGXM-7458）。
 *
 * <p>口径（评审稿第 3 节）：</p>
 * <ul>
 *   <li>频率按 租户+组织+员工 聚合全部 CLI 令牌，短时超限只冷却 CLI，不写网页全站锁定；</li>
 *   <li>详情按业务档案归一键当日去重，与网页共用浏览计数、限额、梯次、锁定、白名单和解锁窗口；</li>
 *   <li>列表/搜索按实际返回的不同档案 ID 跨条件、页码、令牌去重累计，达上限暂停新增名录返回；</li>
 *   <li>多组织分别计量（Key 自带租户/组织前缀）；邮件列表/搜索计入频率，邮件详情以 mail:{id} 走详情计数；</li>
 *   <li>身份缺失或计量过程异常时 fail-closed，返回 RISK_UNAVAILABLE，由主服务拒绝敏感查询。</li>
 * </ul>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Slf4j
@Service
public class RiskCliMeterService {

    /**
     * 业务日格式，与网页浏览计数保持一致（服务器自然日）。
     */
    private static final String BIZ_DATE_FORMAT = "yyyyMMdd";

    /**
     * 列表档案去重 Hash 保留时长：26 小时，覆盖跨日临界点。
     */
    private static final long LIST_KEY_EXPIRE_SECONDS = 26 * 3600L;

    /**
     * 单次批量权重上限，防止异常大批量参数放大计数。
     */
    private static final long MAX_WEIGHT = 100L;

    /**
     * 频率固定窗口长度（秒），默认 60s；阈值评审稿未给定数值，先给宽松工程默认并支持配置/试点校准。
     */
    @Value("${risk.cli.rate.window-seconds:60}")
    private long rateWindowSeconds;

    /**
     * 单窗口内允许的加权请求数，默认 300；可由配置覆盖。
     */
    @Value("${risk.cli.rate.max-requests:300}")
    private long rateMaxRequests;

    /**
     * 频率触发后的 CLI 冷却时长（秒），评审建议 5 分钟。
     */
    @Value("${risk.cli.rate.cooldown-seconds:300}")
    private long cooldownSeconds;

    /**
     * 列表/搜索每日返回不同档案数上限，0 表示暂不启用（阈值待试点数据确定后按模块细化）。
     */
    @Value("${risk.cli.list.default-daily-limit:0}")
    private long listDailyLimit;

    @Resource
    private RiskCheckService riskCheckService;

    /**
     * CLI 计量统一入口。
     *
     * @param req  计量请求
     * @param user 已认证风控归属用户（由 Controller 从 Token 解析，切换账号时为原始账号）
     * @return 判定结果，HTTP 始终 200，调用方按 allowed/reason 处理
     */
    public RiskCliMeterRespVo meter(RiskCliMeterReqVo req, SimpleUserInfo user) {
        Date now = new Date();
        try {
            if (Objects.isNull(req) || StrUtil.isBlank(req.getMetricType())) {
                return RiskCliMeterRespVo.deny(RiskCliReasonEnum.PARAM_INVALID.name(),
                        "缺少计量类型 metricType", now);
            }
            RiskCliMetricEnum metric;
            try {
                metric = RiskCliMetricEnum.valueOf(req.getMetricType().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                return RiskCliMeterRespVo.deny(RiskCliReasonEnum.PARAM_INVALID.name(),
                        "不支持的计量类型：" + req.getMetricType(), now);
            }

            if (Objects.isNull(user) || Objects.isNull(user.getUserId())
                    || Objects.isNull(user.getTenantId()) || Objects.isNull(user.getOrgId())) {
                // 无法确认租户/组织/员工：fail-closed，不能按匿名放行
                return RiskCliMeterRespVo.deny(RiskCliReasonEnum.RISK_UNAVAILABLE.name(),
                        "无法确认登录身份，已拒绝本次敏感查询，请重新登录后再试", now);
            }

            // 用户级全站锁定优先：日限额梯次产生的锁定对 CLI 同步生效
            Date userBlockUntil = riskCheckService.getCliUserBlockUntil(user);
            if (Objects.nonNull(userBlockUntil)) {
                return RiskCliMeterRespVo.deny(RiskCliReasonEnum.BLOCKED.name(),
                                RiskCliReasonEnum.BLOCKED.getMessage(), now)
                        .setLockUntil(userBlockUntil);
            }

            if (metric == RiskCliMetricEnum.FREQUENCY) {
                return meterFrequency(user, req, now);
            }

            RiskModule module = riskCheckService.resolveCliModule(req.getModuleId(), req.getRequestUri(), user);
            if (Objects.isNull(module)) {
                // 未配置风控或限额为 0 的模块：不计量、不拦截
                return RiskCliMeterRespVo.pass(RiskCliReasonEnum.PASS.name(), "模块未启用风控", now)
                        .setMonitored(Boolean.FALSE);
            }

            RiskCheckResultVo terminal = riskCheckService.checkCliModuleAccess(user, module);
            if (Objects.nonNull(terminal)) {
                return fromCheckResult(terminal, now);
            }

            if (metric == RiskCliMetricEnum.DETAIL) {
                if (StrUtil.isBlank(req.getArchiveKey())) {
                    return RiskCliMeterRespVo.deny(RiskCliReasonEnum.PARAM_INVALID.name(),
                                    "详情计量缺少档案标识 archiveKey", now)
                            .setModuleId(module.getModuleId())
                            .setModuleName(module.getModuleName());
                }
                RiskCheckResultVo detail = riskCheckService.countCliArchive(
                        user, module, req.getArchiveKey().trim());
                return fromCheckResult(detail, now);
            }

            return meterList(user, module, req.getArchiveIds(), now);
        } catch (Exception e) {
            // 锁定状态/额度/计数存储异常：CLI 敏感查询 fail-closed；帮助与状态查询应由主服务豁免调用
            log.error("CLI 风控计量异常，按 RISK_UNAVAILABLE 拒绝。userId={}, metric={}",
                    Objects.isNull(user) ? null : user.getUserId(),
                    Objects.isNull(req) ? null : req.getMetricType(), e);
            return RiskCliMeterRespVo.deny(RiskCliReasonEnum.RISK_UNAVAILABLE.name(),
                    RiskCliReasonEnum.RISK_UNAVAILABLE.getMessage(), now);
        }
    }

    /**
     * 频率冷却计量：员工级固定窗口加权计数，超限写短 TTL 冷却标记。
     * 不写模块/用户级锁定，网页浏览不受短时频率冷却影响。
     */
    private RiskCliMeterRespVo meterFrequency(SimpleUserInfo user, RiskCliMeterReqVo req, Date now) {
        long weight = normalizeWeight(req.getWeight());
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        Long userId = user.getUserId();

        String cooldownKey = RiskRedisKeyEnum.RISK_CLI_COOLDOWN.getRealKey(tenantId, orgId, userId);
        Object cooldownUntil = RedisUtil.strGet(cooldownKey);
        if (Objects.nonNull(cooldownUntil)) {
            long retrySeconds = (parseLong(cooldownUntil) - now.getTime()) / 1000L;
            if (retrySeconds > 0) {
                return RiskCliMeterRespVo.deny(RiskCliReasonEnum.COOLDOWN.name(),
                                "操作过于频繁，请 " + retrySeconds + " 秒后再试", now)
                        .setRetryAfterSeconds(retrySeconds);
            }
            RedisUtil.delete(cooldownKey);
        }

        long windowSeconds = Math.max(rateWindowSeconds, 1L);
        long windowIndex = now.getTime() / 1000L / windowSeconds;
        String rateKey = RiskRedisKeyEnum.RISK_CLI_RATE_WINDOW.getRealKey(
                tenantId, orgId, userId, windowIndex);
        Long current = RedisUtil.strIncrement(rateKey, weight);
        if (Objects.isNull(current)) {
            // GGXM-7458 RISK-03：计数存储未返回结果时不能按 weight 假定放行，抛出由入口兜底为 RISK_UNAVAILABLE
            throw new IllegalStateException("CLI 频率计数存储不可用，userId=" + userId);
        }
        if (current <= weight) {
            RedisUtil.setExpireByKey(rateKey, windowSeconds + 5L);
        }

        long remain = Math.max(rateMaxRequests - current, 0L);
        if (current > rateMaxRequests) {
            RedisUtil.strSet(cooldownKey, now.getTime() + cooldownSeconds * 1000L, cooldownSeconds);
            return RiskCliMeterRespVo.deny(RiskCliReasonEnum.COOLDOWN.name(),
                            "操作过于频繁，已临时冷却 " + cooldownSeconds + " 秒，期间请停止自动重试", now)
                    .setCount(current)
                    .setLimit(rateMaxRequests)
                    .setRemain(0L)
                    .setRetryAfterSeconds(cooldownSeconds);
        }

        return RiskCliMeterRespVo.pass(RiskCliReasonEnum.PASS.name(), null, now)
                .setCount(current)
                .setLimit(rateMaxRequests)
                .setRemain(remain);
    }

    /**
     * 列表/搜索返回档案量计量：按档案 ID 当日去重，跨查询条件、页码与 CLI 令牌共享同一集合。
     * 本次新增后若超过上限，回滚本次新写入的 ID 并拒绝新增名录返回；已在集合中的历史档案不重复计数、
     * 仍可按详情额度访问。空列表不增加计数。
     */
    private RiskCliMeterRespVo meterList(SimpleUserInfo user, RiskModule module,
                                         List<String> archiveIds, Date now) {
        if (listDailyLimit <= 0) {
            return RiskCliMeterRespVo.pass(RiskCliReasonEnum.PASS.name(), "列表返回量限额未启用", now)
                    .setModuleId(module.getModuleId())
                    .setModuleName(module.getModuleName());
        }

        String bizDate = DateUtil.format(now, BIZ_DATE_FORMAT);
        String listKey = RiskRedisKeyEnum.RISK_CLI_LIST_RESOURCE.getRealKey(
                user.getTenantId(), user.getOrgId(), user.getUserId(),
                module.getModuleId(), bizDate);

        long before = defaultZero(RedisUtil.hashGetSize(listKey));
        Set<String> distinctIds = normalizeIds(archiveIds);
        if (CollUtil.isEmpty(distinctIds)) {
            return RiskCliMeterRespVo.pass(RiskCliReasonEnum.PASS.name(), null, now)
                    .setModuleId(module.getModuleId())
                    .setModuleName(module.getModuleName())
                    .setCount(before)
                    .setLimit(listDailyLimit)
                    .setRemain(Math.max(listDailyLimit - before, 0L));
        }

        List<String> addedIds = new ArrayList<>();
        for (String id : distinctIds) {
            if (Boolean.TRUE.equals(RedisUtil.hashPutIfAbsent(listKey, id, 1L))) {
                addedIds.add(id);
            }
        }
        RedisUtil.setExpireByKey(listKey, LIST_KEY_EXPIRE_SECONDS);

        long after = defaultZero(RedisUtil.hashGetSize(listKey));
        if (after > listDailyLimit) {
            // 整批新增回滚，保证“最后一页不越限”；此前已存在的 ID 不属于本次新增，不予删除
            if (CollUtil.isNotEmpty(addedIds)) {
                RedisUtil.hashDelByKeyAndHashKey(listKey, addedIds.toArray());
            }
            long safeCount = Math.max(after - addedIds.size(), before);
            return RiskCliMeterRespVo.deny(RiskCliReasonEnum.LIST_LIMIT.name(),
                            "今日列表返回档案数已达上限，暂停返回新增名录；已查询过的档案仍可查看详情", now)
                    .setModuleId(module.getModuleId())
                    .setModuleName(module.getModuleName())
                    .setCount(safeCount)
                    .setLimit(listDailyLimit)
                    .setRemain(0L);
        }

        return RiskCliMeterRespVo.pass(RiskCliReasonEnum.PASS.name(), null, now)
                .setModuleId(module.getModuleId())
                .setModuleName(module.getModuleName())
                .setCount(after)
                .setLimit(listDailyLimit)
                .setRemain(Math.max(listDailyLimit - after, 0L));
    }

    /**
     * 将网页/详情共用判定结果映射为 CLI 响应。
     */
    private RiskCliMeterRespVo fromCheckResult(RiskCheckResultVo check, Date now) {
        Long count = toLong(check.getBrowseCount());
        Long limit = toLong(check.getEffectiveLimit());
        Long remain = toLong(check.getRemainCount());

        if (Boolean.TRUE.equals(check.getBlocked())) {
            return RiskCliMeterRespVo.deny(RiskCliReasonEnum.BLOCKED.name(), check.getMessage(), now)
                    .setModuleId(check.getModuleId())
                    .setModuleName(check.getModuleName())
                    .setCount(count)
                    .setLimit(limit)
                    .setRemain(remain)
                    .setLockUntil(check.getLockUntil())
                    .setEventId(check.getEventId());
        }

        RiskCliMeterRespVo resp = RiskCliMeterRespVo.pass(RiskCliReasonEnum.PASS.name(),
                        check.getMessage(), now)
                .setModuleId(check.getModuleId())
                .setModuleName(check.getModuleName())
                .setCount(count)
                .setLimit(limit)
                .setRemain(remain)
                .setEventId(check.getEventId())
                .setWhitelisted(check.getWhitelisted())
                .setUnlocked(check.getUnlocked())
                .setUnlockUntil(check.getUnlockUntil());
        return resp;
    }

    private long normalizeWeight(Integer weight) {
        if (Objects.isNull(weight) || weight <= 0) {
            return 1L;
        }
        return Math.min(weight.longValue(), MAX_WEIGHT);
    }

    private Set<String> normalizeIds(List<String> archiveIds) {
        Set<String> distinct = new LinkedHashSet<>();
        if (CollUtil.isEmpty(archiveIds)) {
            return distinct;
        }
        for (String id : archiveIds) {
            if (StrUtil.isNotBlank(id)) {
                distinct.add(id.trim());
            }
        }
        return distinct;
    }

    private long parseLong(Object value) {
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private long defaultZero(Long value) {
        return Objects.isNull(value) ? 0L : value;
    }

    private Long toLong(Integer value) {
        return Objects.isNull(value) ? null : value.longValue();
    }
}
