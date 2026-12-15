package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskBrowseStat;
import com.huake.erp.risk.model.entity.RiskEvent;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskSimulateReqVo;
import com.huake.erp.risk.dao.RiskBrowseStatMapper;
import com.huake.erp.risk.dao.RiskEventMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 风控-使用量模拟操作服务
 * <p>供【使用量查看】页模拟访问/通过人机验证/临时解锁，观察计数、梯次与拦截联动</p>
 *
 * @author workbuddy
 * @since 2026-08-11
 */
@Slf4j
@Service
public class RiskSimulateService {

    /**
     * 日期格式（Redis 计数 key 后缀）
     */
    private static final String DAY_PATTERN = "yyyyMMdd";

    @Resource
    private RiskBrowseStatMapper riskBrowseStatMapper;

    @Resource
    private RiskEventMapper riskEventMapper;

    /**
     * 模拟操作入口
     *
     * @param reqVo 模拟参数
     * @return 结果
     */
    public BaseResult<Void> simulate(RiskSimulateReqVo reqVo) {
        Long userId = reqVo.getUserId();
        Long moduleId = reqVo.getModuleId();
        String action = StrUtil.blankToDefault(reqVo.getAction(), "");
        if (RiskEnums.HandleType.NOTIFY_ONLY.getValue().equals(action)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_SIMULATE_ACTION_INVALID);
        }
        switch (action) {
            case "ACCESS" -> {
                int count = Math.max(ObjectUtil.defaultIfNull(reqVo.getCount(), 1), 1);
                incrementCount(userId, moduleId, count);
            }
            case "UNLOCK", "CAPTCHA" -> resetBlockAndCount(userId, moduleId, "CAPTCHA".equals(action));
            default -> {
                return BaseResult.ofFail(RiskErrorCode.RISK_SIMULATE_ACTION_INVALID);
            }
        }
        return BaseResult.ofSuccess(null);
    }

    /**
     * 模拟访问：累加计数（Redis 主计数，DB 兜底同步）
     */
    private void incrementCount(Long userId, Long moduleId, int count) {
        Date today = DateUtil.beginOfDay(new Date());
        Long tenantId = SecurityUtil.getCurrentTenantId();
        Long orgId = SecurityUtil.getCurrentOrgId();
        try {
            String day = DateUtil.format(today, DAY_PATTERN);
            String key = RiskRedisKeyEnum.RISK_BROWSE_COUNT.getRealKey(tenantId, orgId, userId, moduleId, day);
            Long result = RedisUtil.strIncrement(key, (long) count);
            if (ObjectUtil.isNotNull(result) && result == count) {
                RedisUtil.setExpireByKey(key, RiskRedisKeyEnum.RISK_BROWSE_COUNT.getExpire());
            }
        } catch (Exception e) {
            log.warn("模拟访问写 Redis 计数失败，userId={}, moduleId={}", userId, moduleId, e);
        }
        // DB 兜底同步累加，保证降级链路同样可见
        try {
            RiskBrowseStat stat = new RiskBrowseStat();
            stat.setStatId(IdWorker.getId());
            stat.setUserId(userId);
            stat.setModuleId(moduleId);
            stat.setStatDate(today);
            stat.setBrowseCount(count);
            stat.setOrgId(orgId);
            stat.setTenantId(tenantId);
            stat.setCreateBy(userId);
            stat.setUpdateBy(userId);
            // ON DUPLICATE KEY 累加 count 次
            for (int i = 0; i < count; i++) {
                riskBrowseStatMapper.increaseCount(stat);
            }
        } catch (Exception e) {
            log.warn("模拟访问写 DB 计数失败，userId={}, moduleId={}", userId, moduleId, e);
        }
    }

    /**
     * 模拟解锁/通过人机验证：清空拦截状态、当日计数与梯次命中标记
     *
     * @param passChallenge true-通过人机验证：把当天待验证事件置为验证通过；false-临时解锁：把拦截事件置为已解锁
     */
    private void resetBlockAndCount(Long userId, Long moduleId, boolean passChallenge) {
        Date today = DateUtil.beginOfDay(new Date());
        Long tenantId = SecurityUtil.getCurrentTenantId();
        Long orgId = SecurityUtil.getCurrentOrgId();
        try {
            String day = DateUtil.format(today, DAY_PATTERN);
            RedisUtil.delete(RiskRedisKeyEnum.RISK_BLOCK_STATUS.getRealKey(tenantId, orgId, userId, moduleId));
            RedisUtil.delete(RiskRedisKeyEnum.RISK_BROWSE_COUNT.getRealKey(tenantId, orgId, userId, moduleId, day));
            RedisUtil.delete(RiskRedisKeyEnum.RISK_UNLOCK_WINDOW.getRealKey(tenantId, orgId, userId, moduleId));
            // 清理该用户+模块的梯次命中标记
            List<Long> tierItemIds = riskEventMapper.selectTierItemIdsByUserModule(userId, moduleId);
            if (CollUtil.isNotEmpty(tierItemIds)) {
                for (Long itemId : tierItemIds) {
                    RedisUtil.delete(RiskRedisKeyEnum.RISK_TIER_HIT.getRealKey(tenantId, orgId, userId, moduleId, itemId, day));
                }
            }
            // 清理用户级全局拦截状态（模拟解锁后该用户解除全站拦截）
            RedisUtil.delete(RiskRedisKeyEnum.RISK_USER_BLOCK_STATUS.getRealKey(tenantId, orgId, userId));
        } catch (Exception e) {
            log.warn("模拟解锁清理 Redis 缓存失败，userId={}, moduleId={}", userId, moduleId, e);
        }
        // 事件状态按动作区分：通过人机验证→验证通过；临时解锁→拦截的事件置为已解锁
        try {
            RiskEvent update = new RiskEvent();
            update.setStatus(passChallenge
                    ? RiskEnums.EventStatus.CHALLENGE_PASSED.getValue()
                    : RiskEnums.EventStatus.UNLOCKED.getValue());
            if (!passChallenge) {
                update.setLockUntil(new Date());
            }
            riskEventMapper.update(update, new LambdaQueryWrapper<RiskEvent>()
                    .eq(RiskEvent::getUserId, userId)
                    .eq(RiskEvent::getModuleId, moduleId)
                    .eq(RiskEvent::getStatus, passChallenge
                            ? RiskEnums.EventStatus.PENDING_CHALLENGE.getValue()
                            : RiskEnums.EventStatus.BLOCKED.getValue()));
        } catch (Exception e) {
            log.warn("模拟解锁更新事件状态失败，userId={}, moduleId={}", userId, moduleId, e);
        }
        // 降级链路计数归零
        try {
            List<RiskBrowseStat> stats = riskBrowseStatMapper.selectByDate(today,
                    List.of(userId), List.of(moduleId));
            if (CollUtil.isNotEmpty(stats)) {
                for (RiskBrowseStat stat : stats) {
                    RiskBrowseStat newValue = new RiskBrowseStat();
                    newValue.setStatId(stat.getStatId());
                    newValue.setBrowseCount(0);
                    riskBrowseStatMapper.updateById(newValue);
                }
            }
        } catch (Exception e) {
            log.warn("模拟解锁重置 DB 计数失败，userId={}, moduleId={}", userId, moduleId, e);
        }
    }

}