package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskGlobalTierSaveVo;
import com.huake.erp.risk.dao.RiskGlobalTierItemMapper;
import com.huake.erp.risk.dao.RiskGlobalTierMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 风控-全局统一梯次基线服务
 * <p>PRD P0：租户+组织内单例，所有受控模块共用同一套梯次；
 * 百分比梯次按用户「生效限额」动态换算实际阈值，绝对值梯次直接取配置值</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskGlobalTierService extends ServiceImpl<RiskGlobalTierMapper, RiskGlobalTier> {

    /**
     * 梯次明细最大条数
     */
    private static final int MAX_ITEM_SIZE = 10;
    /**
     * 百分比触发值上限
     */
    private static final int MAX_PERCENT = 999;
    /**
     * 锁定小时数上限
     */
    private static final int MAX_LOCK_HOURS = 24;

    @Resource
    private RiskGlobalTierItemMapper riskGlobalTierItemMapper;

    @Resource
    private RiskAuditLogService riskAuditLogService;

    /**
     * 查询全局梯次配置（含明细与示例阈值）
     *
     * @return 全局梯次配置
     */
    public BaseResult<RiskGlobalTier> getConfig() {
        RiskGlobalTier tier = loadTier();
        if (Objects.isNull(tier)) {
            // 尚未配置时返回一份默认草稿，前端可直接编辑保存
            tier = new RiskGlobalTier();
            tier.setNotifyChannels(RiskEnums.NotifyChannel.STATION.getValue());
            tier.setUnlockPolicy(RiskEnums.LockPolicy.DAWN.getValue());
            tier.setEnabled(1);
            tier.setItems(new ArrayList<>());
            return BaseResult.ofSuccess(tier);
        }
        List<RiskGlobalTierItem> items = riskGlobalTierItemMapper.selectByTierId(tier.getTierId());
        tier.setItems(items);
        return BaseResult.ofSuccess(tier);
    }

    /**
     * 保存全局梯次配置（头 + 明细整体覆盖保存）
     *
     * @param saveVo 保存参数
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> saveConfig(RiskGlobalTierSaveVo saveVo) {
        BaseResult<Integer> checkResult = checkSaveVo(saveVo);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        Long userId = SecurityUtil.getCurrentUserId();
        Long orgId = SecurityUtil.getCurrentOrgId();
        RiskGlobalTier origin = loadTier();
        RiskGlobalTier tier = new RiskGlobalTier();
        tier.setNotifyChannels(CollUtil.join(saveVo.getNotifyChannels(), StrUtil.COMMA));
        tier.setUnlockPolicy(saveVo.getUnlockPolicy());
        tier.setForceUnlockHours(RiskEnums.LockPolicy.FORCE.getValue().equals(saveVo.getUnlockPolicy())
                ? saveVo.getForceUnlockHours() : null);
        tier.setEnabled(ObjectUtil.defaultIfNull(saveVo.getEnabled(), 1));
        tier.setOrgId(orgId);
        int rows;
        if (Objects.isNull(origin)) {
            tier.setTierId(IdWorker.getId());
            rows = baseMapper.insert(tier);
        } else {
            tier.setTierId(origin.getTierId());
            rows = baseMapper.updateById(tier);
        }
        // 明细整体覆盖：先逻辑删除旧行，再按顺序重建
        riskGlobalTierItemMapper.deleteByTierId(tier.getTierId(), userId);
        List<RiskGlobalTierItem> items = saveVo.getItems();
        for (int i = 0; i < items.size(); i++) {
            RiskGlobalTierItem item = items.get(i);
            item.setItemId(IdWorker.getId());
            item.setTierId(tier.getTierId());
            item.setOrgId(orgId);
            item.setSortNo(ObjectUtil.defaultIfNull(item.getSortNo(), i + 1));
            item.setEnabled(ObjectUtil.defaultIfNull(item.getEnabled(), 1));
            item.setLockPolicy(CharSequenceUtil.blankToDefault(item.getLockPolicy(),
                    RiskEnums.LockPolicy.FOLLOW_GLOBAL.getValue()));
            if (!RiskEnums.LockPolicy.FORCE.getValue().equals(item.getLockPolicy())) {
                item.setLockHours(null);
            }
            riskGlobalTierItemMapper.insert(item);
        }
        tier.setItems(items);
        clearTierCache();
        riskAuditLogService.record(Objects.isNull(origin) ? RiskEnums.AuditAction.CREATE : RiskEnums.AuditAction.UPDATE,
                RiskEnums.AuditTarget.TIER, tier.getTierId(), origin, tier);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 加载启用中的全局梯次配置（含启用明细，缓存 10 分钟，供风控判定链路使用）
     *
     * @return 全局梯次配置，未配置或已停用时返回 null
     */
    public RiskGlobalTier loadEnabledTier() {
        String cacheKey = RiskRedisKeyEnum.RISK_TIER_CONFIG.getRealKey(SecurityUtil.getCurrentTenantId(),
                SecurityUtil.getCurrentOrgId());
        RiskGlobalTier cached = RedisUtil.strGet(cacheKey);
        if (Objects.nonNull(cached)) {
            return cached;
        }
        RiskGlobalTier tier = loadTier();
        // 风控表 enabled 约定 1=启用（见 risk_control.sql：risk_module/risk_global_tier/risk_global_tier_item 均为 0-停用 1-启用）。
        // 注意：全局 EnableDisableEnum.ENABLE 的值为 0，与本案相反，此处务必用字面量 1，勿混用该枚举。
        if (Objects.isNull(tier) || !Objects.equals(tier.getEnabled(), 1)) {
            return null;
        }
        List<RiskGlobalTierItem> items = riskGlobalTierItemMapper.selectByTierId(tier.getTierId()).stream()
                .filter(item -> Objects.equals(item.getEnabled(), 1))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(items)) {
            return null;
        }
        tier.setItems(items);
        RedisUtil.strSet(cacheKey, tier, RiskRedisKeyEnum.RISK_TIER_CONFIG.getExpire());
        return tier;
    }

    /**
     * 清除全局梯次缓存
     */
    public void clearTierCache() {
        try {
            RedisUtil.delete(RiskRedisKeyEnum.RISK_TIER_CONFIG.getRealKey(SecurityUtil.getCurrentTenantId(),
                    SecurityUtil.getCurrentOrgId()));
        } catch (Exception e) {
            log.warn("清除全局梯次缓存失败", e);
        }
    }

    /**
     * 计算梯次实际阈值
     * <p>PERCENT：向上取整(生效限额 × 百分比 / 100)，最小为 1；ABSOLUTE：直接取触发值</p>
     *
     * @param item           梯次明细
     * @param effectiveLimit 用户在该模块上的生效限额
     * @return 实际阈值
     */
    public static int calcActualThreshold(RiskGlobalTierItem item, Integer effectiveLimit) {
        int triggerValue = ObjectUtil.defaultIfNull(item.getTriggerValue(), 0);
        if (RiskEnums.TriggerType.ABSOLUTE.getValue().equals(item.getTriggerType())) {
            return triggerValue;
        }
        int limit = ObjectUtil.defaultIfNull(effectiveLimit, 0);
        int threshold = (int) Math.ceil(limit * triggerValue / 100.0D);
        return Math.max(threshold, 1);
    }

    /**
     * 查询组织内的梯次头（单例）
     */
    private RiskGlobalTier loadTier() {
        LambdaQueryWrapper<RiskGlobalTier> lqw = new LambdaQueryWrapper<RiskGlobalTier>()
                .eq(RiskGlobalTier::getOrgId, SecurityUtil.getCurrentOrgId())
                .orderByDesc(RiskGlobalTier::getTierId)
                .last("limit 1");
        return baseMapper.selectOne(lqw);
    }

    /**
     * 保存参数校验
     */
    private BaseResult<Integer> checkSaveVo(RiskGlobalTierSaveVo saveVo) {
        List<RiskGlobalTierItem> items = saveVo.getItems();
        if (CollUtil.isEmpty(items)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_TIER_ITEM_EMPTY);
        }
        if (items.size() > MAX_ITEM_SIZE) {
            return BaseResult.ofFail(RiskErrorCode.RISK_TIER_ITEM_LIMIT);
        }
        if (CollUtil.isEmpty(saveVo.getNotifyChannels())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_TIER_NOTIFY_CHANNEL_EMPTY);
        }
        if (RiskEnums.LockPolicy.FORCE.getValue().equals(saveVo.getUnlockPolicy())
                && invalidLockHours(saveVo.getForceUnlockHours())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_TIER_LOCK_HOURS_INVALID);
        }
        // 明细按排序号归一，便于校验同类型触发值递增
        items.sort((o1, o2) -> ObjectUtil.compare(ObjectUtil.defaultIfNull(o1.getSortNo(), 0),
                ObjectUtil.defaultIfNull(o2.getSortNo(), 0)));
        Set<String> triggerKeys = new HashSet<>(items.size());
        Integer lastPercent = null;
        Integer lastAbsolute = null;
        for (RiskGlobalTierItem item : items) {
            if (invalidTrigger(item)) {
                return BaseResult.ofFail(RiskErrorCode.RISK_TIER_TRIGGER_INVALID);
            }
            if (RiskEnums.LockPolicy.FORCE.getValue().equals(item.getLockPolicy())
                    && invalidLockHours(item.getLockHours())) {
                return BaseResult.ofFail(RiskErrorCode.RISK_TIER_LOCK_HOURS_INVALID);
            }
            if (!triggerKeys.add(item.getTriggerType() + StrUtil.COLON + item.getTriggerValue())) {
                return BaseResult.ofFail(RiskErrorCode.RISK_TIER_TRIGGER_DUPLICATE);
            }
            if (RiskEnums.TriggerType.PERCENT.getValue().equals(item.getTriggerType())) {
                if (Objects.nonNull(lastPercent) && item.getTriggerValue() <= lastPercent) {
                    return BaseResult.ofFail(RiskErrorCode.RISK_TIER_TRIGGER_NOT_ASC);
                }
                lastPercent = item.getTriggerValue();
            } else {
                if (Objects.nonNull(lastAbsolute) && item.getTriggerValue() <= lastAbsolute) {
                    return BaseResult.ofFail(RiskErrorCode.RISK_TIER_TRIGGER_NOT_ASC);
                }
                lastAbsolute = item.getTriggerValue();
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 触发类型/触发值是否非法
     */
    private boolean invalidTrigger(RiskGlobalTierItem item) {
        Integer triggerValue = item.getTriggerValue();
        if (Objects.isNull(triggerValue) || triggerValue <= 0) {
            return true;
        }
        if (RiskEnums.TriggerType.PERCENT.getValue().equals(item.getTriggerType())) {
            return triggerValue > MAX_PERCENT;
        }
        return !RiskEnums.TriggerType.ABSOLUTE.getValue().equals(item.getTriggerType());
    }

    /**
     * 锁定小时数是否非法
     */
    private boolean invalidLockHours(Integer hours) {
        return Objects.isNull(hours) || hours <= 0 || hours > MAX_LOCK_HOURS;
    }

}
