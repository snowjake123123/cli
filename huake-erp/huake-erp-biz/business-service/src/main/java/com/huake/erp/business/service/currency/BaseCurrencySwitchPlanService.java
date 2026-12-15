package com.huake.erp.business.service.currency;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.business.vo.req.OrgBaseCurrencySwitchSaveReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.OrgBaseCurrencyLockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 本位币切换计划的声明式事务单元，调用方持有组织锁至事务提交。
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Slf4j
@Service
public class BaseCurrencySwitchPlanService extends ServiceImpl<BaseCurrencySwitchBatchMapper, BizBaseCurrencySwitchBatch> {

    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;
    @Resource
    private OrgBaseCurrencyLockService lockService;
    @Resource
    private BaseCurrencyPrecheckService precheckService;

    /**
     * 完整预检通过后新建、幂等复用或替换待执行计划；指定记录 ID 时仅改期。
     *
     * @param request 本位币设置请求
     * @return 切换记录 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long savePlan(OrgBaseCurrencySwitchSaveReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.info("保存本位币切换计划，orgId = {}, switchId = {}", simpleUser.getOrgId(), request.getSwitchId());
        // 1. 请求字段与币别校验。
        if (!SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey().equals(request.getParamKey())
                || request.getScheduledTime() == null || StrUtil.isBlank(request.getParamValue())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 受理前先阻止已有单据组织，拒绝时不建计划、不冻结、不踢人。
        lockService.assertSwitchAllowed(simpleUser.getOrgId(), simpleUser.getTenantId());
        String target = StrUtil.trim(request.getParamValue()).toUpperCase(Locale.ROOT);
        orgBaseCurrencyService.assertCurrencySelectable(target);
        String current = orgBaseCurrencyService.getOrgBaseCurrency(simpleUser.getOrgId(), simpleUser.getTenantId());
        if (current.equalsIgnoreCase(target)) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SAME);
        }
        Date scheduledTime = new Date(request.getScheduledTime().getTime() / 1000 * 1000);
        // 2. 非待执行的活动记录禁止修改或再次发起。
        List<BizBaseCurrencySwitchBatch> active = list(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                .eq(BizBaseCurrencySwitchBatch::getOrgId, simpleUser.getOrgId())
                .in(BizBaseCurrencySwitchBatch::getStatus, List.of(0, 1, 2, 4)));
        if (active.stream().anyMatch(batch -> !Objects.equals(batch.getStatus(), 1)) || active.size() > 1) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_BATCH_CONFLICT);
        }
        // 3. 完整预检同步返回；失败时不改期、不取消旧计划，也不创建新批次。
        if (JHLongUtil.isNotNullOrZero(request.getSwitchId())) {
            return reschedule(request.getSwitchId(), current, target, scheduledTime, simpleUser);
        }
        validateBeforeSave(current, target, simpleUser);
        BizBaseCurrencySwitchBatch previous = active.isEmpty() ? null : active.get(0);
        if (previous != null && target.equals(previous.getToCurrencyName())
                && Objects.equals(scheduledTime, previous.getScheduledTime())) {
            log.info("本位币切换计划幂等复用，switchId = {}", previous.getId());
            return previous.getId();
        }
        // 4. 取消旧计划与新建在同一事务，失败时保留旧计划。
        if (previous != null) {
            cancelPending(previous.getId(), "被新的切换计划替换", simpleUser.getOrgId());
        }
        MBaseData fromData = orgBaseCurrencyService.findCurrencyData(current);
        MBaseData toData = orgBaseCurrencyService.findCurrencyData(target);
        BizBaseCurrencySwitchBatch batch = new BizBaseCurrencySwitchBatch();
        batch.setOrgId(simpleUser.getOrgId());
        batch.setFromCurrencyName(current);
        batch.setFromCurrencyId(fromData == null ? null : fromData.getBaseDataId());
        batch.setToCurrencyName(target);
        batch.setToCurrencyId(toData == null ? null : toData.getBaseDataId());
        batch.setOperatorId(simpleUser.getUserId());
        batch.setStatus(1);
        batch.setScheduledTime(scheduledTime);
        batch.setFallbackDateCount(0);
        save(batch);
        log.info("本位币切换计划已保存，switchId = {}, orgId = {}, scheduledTime = {}",
                batch.getId(), simpleUser.getOrgId(), scheduledTime);
        return batch.getId();
    }

    /**
     * 使用当前组织数据及检查时间完整预检，未来计划不要求尚未发布的未来牌价。
     *
     * @param current 当前本位币
     * @param target 目标本位币
     * @param simpleUser 当前登录用户及租户组织
     */
    private void validateBeforeSave(String current, String target, SimpleUserInfo simpleUser) {
        BizBaseCurrencySwitchBatch context = new BizBaseCurrencySwitchBatch();
        context.setOrgId(simpleUser.getOrgId());
        context.setTenantId(simpleUser.getTenantId());
        context.setFromCurrencyName(current);
        context.setToCurrencyName(target);
        context.setStartTime(new Date());
        log.info("本位币切换保存前完整预检开始，orgId = {}, {} -> {}", simpleUser.getOrgId(), current, target);
        precheckService.assertPassed(precheckService.precheck(context));
        log.info("本位币切换保存前完整预检通过，orgId = {}", simpleUser.getOrgId());
    }

    /**
     * 取消待执行计划；已取消记录幂等成功，其他组织视为不存在。
     *
     * @param switchId 切换记录 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelPlan(Long switchId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BizBaseCurrencySwitchBatch batch = requireCurrentOrgBatch(switchId, simpleUser.getOrgId());
        if (Objects.equals(batch.getStatus(), 6)) {
            return;
        }
        cancelPending(switchId, "用户取消切换计划", simpleUser.getOrgId());
        log.info("本位币切换计划已取消，switchId = {}, operatorId = {}", switchId, simpleUser.getUserId());
    }

    private Long reschedule(Long switchId, String current, String target, Date scheduledTime, SimpleUserInfo simpleUser) {
        BizBaseCurrencySwitchBatch batch = requireCurrentOrgBatch(switchId, simpleUser.getOrgId());
        if (!Objects.equals(batch.getStatus(), 1)) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_STATUS_INVALID);
        }
        if (!target.equals(batch.getToCurrencyName())) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_TARGET_IMMUTABLE);
        }
        validateBeforeSave(current, target, simpleUser);
        if (!Objects.equals(scheduledTime, batch.getScheduledTime())) {
            boolean updated = update(Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                    .set(BizBaseCurrencySwitchBatch::getScheduledTime, scheduledTime)
                    .set(BizBaseCurrencySwitchBatch::getOperatorId, simpleUser.getUserId())
                    .eq(BizBaseCurrencySwitchBatch::getId, switchId)
                    .eq(BizBaseCurrencySwitchBatch::getOrgId, simpleUser.getOrgId())
                    .eq(BizBaseCurrencySwitchBatch::getStatus, 1));
            if (!updated) {
                throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_STATUS_INVALID);
            }
        }
        log.info("本位币切换计划改期完成，switchId = {}, scheduledTime = {}", switchId, scheduledTime);
        return switchId;
    }

    private BizBaseCurrencySwitchBatch requireCurrentOrgBatch(Long switchId, Long orgId) {
        if (!JHLongUtil.isNotNullOrZero(switchId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizBaseCurrencySwitchBatch batch = getOne(Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                .eq(BizBaseCurrencySwitchBatch::getId, switchId)
                .eq(BizBaseCurrencySwitchBatch::getOrgId, orgId));
        if (batch == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return batch;
    }

    private void cancelPending(Long switchId, String reason, Long orgId) {
        boolean updated = update(Wrappers.<BizBaseCurrencySwitchBatch>lambdaUpdate()
                .set(BizBaseCurrencySwitchBatch::getStatus, 6)
                .set(BizBaseCurrencySwitchBatch::getErrorMsg, reason)
                .eq(BizBaseCurrencySwitchBatch::getId, switchId)
                .eq(BizBaseCurrencySwitchBatch::getOrgId, orgId)
                .eq(BizBaseCurrencySwitchBatch::getStatus, 1));
        if (!updated) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_STATUS_INVALID);
        }
    }
}
