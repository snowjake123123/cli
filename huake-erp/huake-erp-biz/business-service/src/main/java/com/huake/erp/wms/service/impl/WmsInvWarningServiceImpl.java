package com.huake.erp.wms.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.ExternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.ScheduleObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.dao.WmsInvWarningResultMapper;
import com.huake.erp.wms.dao.WmsInvWarningRuleMapper;
import com.huake.erp.wms.dao.WmsInvWarningRuleProductRelMapper;
import com.huake.erp.wms.entity.WmsInvWarningRule;
import com.huake.erp.wms.entity.WmsInvWarningRuleProductRel;
import com.huake.erp.wms.enums.WmsInvWarningLevelTypeEnum;
import com.huake.erp.wms.event.WmsInvWarningRuleChangedEvent;
import com.huake.erp.wms.service.WmsInvWarningResultService;
import com.huake.erp.wms.service.WmsInvWarningResultWriterService;
import com.huake.erp.wms.service.WmsInvWarningService;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleProductReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleProductsQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleQueryReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningRuleReqVo;
import com.huake.erp.wms.vo.req.WmsInvWarningStatisticalReq;
import com.huake.erp.wms.vo.resp.WmsInvWarningChartResp;
import com.huake.erp.wms.vo.resp.WmsInvWarningProductChartData;
import com.huake.erp.wms.vo.resp.WmsInvWarningRuleRespVo;
import com.huake.erp.wms.vo.resp.WmsInvWarningStatisticalDetailsVo;
import com.huake.erp.wms.vo.resp.WmsRealTimeWarningPdVo;
import com.huake.erp.wms.vo.resp.WmsRealTimeWarningRuleVO;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 库存预警服务实现类
 *
 * @author system
 * @since 2023-04-03
 */
@Slf4j
@Service
public class WmsInvWarningServiceImpl extends ServiceImpl<WmsInvWarningRuleMapper, WmsInvWarningRule>
        implements WmsInvWarningService {

    @Resource
    private WmsInvWarningRuleMapper warningRuleMapper;

    @Resource
    private WmsInvWarningRuleProductRelMapper warningRuleProductRelMapper;

    @Resource
    private SysWarehouseService sysWarehouseService;

    @Resource
    private SysScheduleRuleService sysScheduleRuleService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private ExternalMailConfig emailConfig;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource
    private SysParamSettingService sysParamSettingService;

    @Resource
    private WmsInvWarningResultMapper warningResultMapper;

    @Resource
    private WmsInvWarningResultService warningResultService;

    @Resource
    private WmsInvWarningResultWriterService warningResultWriterService;

    @Resource
    private ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> addWarningRule(WmsInvWarningRuleReqVo req) {
        //如果规则名称为空，返回请输入规则名称
        if (StrUtil.isBlank(req.getRuleName())) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NAME_EMPTY);
        }
        // 检查规则名称是否存在
        Integer count = warningRuleMapper.checkRuleNameExist(req.getRuleName(), null);
        if (count != null && count > 0) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NAME_EXIST);
        }

        // 新增规则
        WmsInvWarningRule rule = new WmsInvWarningRule();
        rule.setId(IdWorker.getId());
        BeanUtils.copyProperties(req, rule);
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        rule.setCreateBy(userInfo.getRealName());
        rule.setCreateTime(new Date());
        rule.setUpdateBy(userInfo.getRealName());
        rule.setUpdateTime(new Date());
        rule.setOrgId(userInfo.getOrgId());
        rule.setTenantId(userInfo.getTenantId());

        if (warningRuleMapper.insert(rule) > 0) {
            // 如果有产品列表，批量添加产品关联
            if (CollUtil.isNotEmpty(req.getPdIds())) {
                List<WmsInvWarningRuleProductRel> productRelList = new ArrayList<>();
                for (Long pdId : req.getPdIds()) {
                    WmsInvWarningRuleProductRel productRel = new WmsInvWarningRuleProductRel();
                    productRel.setId(IdWorker.getId());
                    productRel.setRuleId(rule.getId());
                    productRel.setPdId(pdId);
                    productRel.setTenantId(userInfo.getTenantId());
                    productRelList.add(productRel);
                }
                warningRuleProductRelMapper.batchAddWarningProducts(productRelList);
            }
            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            if (rule.getRemindType() == 2) {
                SysScheduleRule scheduleRule = req.getScheduleRule();
                scheduleRule.setObjectId(rule.getId());
                scheduleRule.setObjectType(ScheduleObjTypeEnum.INVENTORY_WARNING_SCHEDULE.getObjType());
                sysScheduleRuleService.save(scheduleRule, new Date(), user.getOrgId());
            }
            publishRuleChanged(rule, false);
            return BaseResult.ofSuccess(rule.getId());
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateWarningRule(WmsInvWarningRuleReqVo req) {
        // 检查规则是否存在
        WmsInvWarningRule existingRule = warningRuleMapper.selectById(req.getId());
        if (existingRule == null) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        // 检查规则名称是否存在（排除自身）
        Integer count = warningRuleMapper.checkRuleNameExist(req.getRuleName(), req.getId());
        if (count != null && count > 0) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NAME_EXIST);
        }

        // 使用UpdateWrapper更新所有字段，包括null值
        UpdateWrapper<WmsInvWarningRule> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", req.getId());

        // 手动设置所有字段，包括可能为null的字段
        updateWrapper.set("rule_name", req.getRuleName());
        updateWrapper.set("remind_type", req.getRemindType());
        updateWrapper.set("notify_user_ids", req.getNotifyUserIds());
        updateWrapper.set("notify_way", req.getNotifyWay());
        updateWrapper.set("warning_level", req.getWarningLevel());
        updateWrapper.set("warning_mode", req.getWarningMode());
        updateWrapper.set("base_max_stock", req.getBaseMaxStock());
        updateWrapper.set("max_warning_percent", req.getMaxWarningPercent());
        updateWrapper.set("base_min_stock", req.getBaseMinStock());
        updateWrapper.set("min_warning_percent", req.getMinWarningPercent());
        updateWrapper.set("max_warning_stock", req.getMaxWarningStock());
        updateWrapper.set("min_warning_stock", req.getMinWarningStock());
        updateWrapper.set("is_enable", req.getIsEnable());
        updateWrapper.set("remark", req.getRemark());
        updateWrapper.set("warning_warehouse_ids", req.getWarningWarehouseIds());

        // 更新时间和更新人
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        updateWrapper.set("update_by", userInfo.getRealName());
        updateWrapper.set("update_time", new Date());

        int updateCount = warningRuleMapper.update(updateWrapper);

        if (updateCount > 0) {
            // 删除现有的产品关联
            warningRuleProductRelMapper.deleteAllProductsByRuleId(req.getId());

            // 如果有产品列表，批量添加新的产品关联
            if (CollUtil.isNotEmpty(req.getPdIds())) {
                List<WmsInvWarningRuleProductRel> productRelList = new ArrayList<>();
                for (Long pdId : req.getPdIds()) {
                    WmsInvWarningRuleProductRel productRel = new WmsInvWarningRuleProductRel();
                    productRel.setRuleId(req.getId());
                    productRel.setPdId(pdId);
                    productRel.setTenantId(userInfo.getTenantId());
                    productRelList.add(productRel);
                }
                warningRuleProductRelMapper.batchAddWarningProducts(productRelList);
            }

            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            if (existingRule.getRemindType() == 2 && req.getRemindType() == 2) {
                SysScheduleRule scheduleRule = req.getScheduleRule();
                scheduleRule.setObjectId(req.getId());
                scheduleRule.setObjectType(ScheduleObjTypeEnum.INVENTORY_WARNING_SCHEDULE.getObjType());
                sysScheduleRuleService.updateSysScheduleRuleById(scheduleRule);
            } else if (existingRule.getRemindType() == 2) {
                // 删除
                sysScheduleRuleService.deleteByObjectIds(Lists.newArrayList(req.getId()), user.getOrgId());
            } else if (req.getRemindType() == 2) {
                // 新增
                SysScheduleRule scheduleRule = req.getScheduleRule();
                scheduleRule.setObjectId(req.getId());
                scheduleRule.setObjectType(ScheduleObjTypeEnum.INVENTORY_WARNING_SCHEDULE.getObjType());
                sysScheduleRuleService.save(scheduleRule, new Date(), user.getOrgId());
            }
            WmsInvWarningRule changedRule = new WmsInvWarningRule();
            changedRule.setId(req.getId());
            changedRule.setOrgId(existingRule.getOrgId());
            changedRule.setIsEnable(req.getIsEnable());
            publishRuleChanged(changedRule, false);
            return BaseResult.ofSuccess();
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteWarningRule(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        // 检查所有规则是否存在
        List<WmsInvWarningRule> existingRules = warningRuleMapper.selectBatchIds(ids);
        if (existingRules.size() != ids.size()) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        // 批量删除规则
        if (warningRuleMapper.deleteBatchIds(ids) > 0) {
            // 批量删除关联产品
            ids.forEach(warningRuleProductRelMapper::deleteAllProductsByRuleId);
            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            sysScheduleRuleService.deleteByObjectIds(ids, user.getOrgId());
            for (WmsInvWarningRule rule : existingRules) {
                publishRuleChanged(rule, true);
            }
            return BaseResult.ofSuccess();
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    public BaseResult<WmsInvWarningRuleRespVo> getWarningRuleDetail(Long id) {
        // 查询规则详情
        WmsInvWarningRuleRespVo ruleDetail = warningRuleMapper.queryRuleDetail(id);
        if (ruleDetail == null || !Objects.equals(ruleDetail.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }
        // 处理BigDecimal类型的字段：baseMaxStock（最大基准库存数）
        if (null != ruleDetail.getBaseMaxStock() && ruleDetail.getBaseMaxStock().compareTo(BigDecimal.ZERO) == 0) {
            ruleDetail.setBaseMaxStock(null);
        }
        // 处理BigDecimal类型的字段：maxWarningStock（最大预警库存）
        if (null != ruleDetail.getMaxWarningStock() && ruleDetail.getMaxWarningStock().compareTo(BigDecimal.ZERO) == 0) {
            ruleDetail.setMaxWarningStock(null);
        }

        // 查询关联产品列表
        List<WmsInvWarningRuleRespVo.ProductInfo> productList = warningRuleProductRelMapper.queryProductsByRuleId(id);
        ruleDetail.setProductList(productList);

        // 设置通知人姓名
        if (ruleDetail.getNotifyUserIds() != null && !ruleDetail.getNotifyUserIds().isEmpty()) {
            List<Long> userIds = Arrays.stream(ruleDetail.getNotifyUserIds().split(","))
                    .map(Long::parseLong)
                    .collect(Collectors.toList());
            Map<Long, String> userIdNameMap = sysUserQueryService.getUserIdNameMapByUserIds(userIds);
            List<String> userNames = userIds.stream()
                    .map(userIdNameMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            ruleDetail.setNotifyUserNames(String.join(",", userNames));
        }

        // 设置仓库信息
        setWarningRuleWarehouseInfo(ruleDetail);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<SysScheduleRule> sysScheduleRules = sysScheduleRuleService.getByObjectId(id, user.getOrgId());
        if (CollUtil.isNotEmpty(sysScheduleRules)) {
            ruleDetail.setScheduleRule(sysScheduleRules.get(0));
        }

        return BaseResult.ofSuccess(ruleDetail);
    }

    @Override
    public BaseResult<Page<WmsInvWarningRuleRespVo>> getWarningRuleList(WmsInvWarningRuleQueryReqVo req) {
        Page<WmsInvWarningRuleRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        // 查询规则列表
        Page<WmsInvWarningRuleRespVo> rulePage = warningRuleMapper.queryRuleList(page, req);

        // 为每个规则设置仓库信息
        if (CollUtil.isNotEmpty(rulePage.getRecords())) {
            rulePage.getRecords().forEach(this::setWarningRuleWarehouseInfo);
        }

        return BaseResult.ofSuccess(rulePage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateRuleStatus(Long id, Integer isEnable) {
        // 检查规则是否存在
        WmsInvWarningRule existingRule = warningRuleMapper.selectById(id);
        if (existingRule == null) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        // 更新规则状态
        WmsInvWarningRule rule = new WmsInvWarningRule();
        rule.setId(id);
        rule.setIsEnable(isEnable);
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        rule.setUpdateBy(userInfo.getRealName());
        rule.setUpdateTime(new Date());

        if (warningRuleMapper.updateById(rule) > 0) {
            existingRule.setIsEnable(isEnable);
            publishRuleChanged(existingRule, false);
            return BaseResult.ofSuccess();
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchUpdateRuleStatus(com.huake.erp.wms.vo.req.WmsInvWarningRuleToggleReqVo req) {
        // 检查参数
        if (CollUtil.isEmpty(req.getIds()) || req.getIsEnabled() == null) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        // 检查规则是否存在
        List<WmsInvWarningRule> existingRules = warningRuleMapper.selectBatchIds(req.getIds());
        if (CollUtil.isEmpty(existingRules) || existingRules.size() != req.getIds().size()) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        // 批量更新规则状态
        List<WmsInvWarningRule> ruleList = new ArrayList<>();
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Date now = new Date();
        for (Long id : req.getIds()) {
            WmsInvWarningRule rule = new WmsInvWarningRule();
            rule.setId(id);
            rule.setIsEnable(req.getIsEnabled());
            rule.setUpdateBy(userInfo.getRealName());
            rule.setUpdateTime(now);
            ruleList.add(rule);
        }

        if (warningRuleMapper.updateBatchById(ruleList) > 0) {
            for (WmsInvWarningRule rule : existingRules) {
                rule.setIsEnable(req.getIsEnabled());
                publishRuleChanged(rule, false);
            }
            return BaseResult.ofSuccess();
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> addWarningProducts(WmsInvWarningRuleProductReqVo req) {
        // 检查规则是否存在
        WmsInvWarningRule existingRule = warningRuleMapper.selectById(req.getRuleId());
        if (existingRule == null) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        if (CollUtil.isEmpty(req.getPdIds())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        // 批量添加产品关联
        List<WmsInvWarningRuleProductRel> productRelList = new ArrayList<>();
        for (Long pdId : req.getPdIds()) {
            WmsInvWarningRuleProductRel productRel = new WmsInvWarningRuleProductRel();
            productRel.setRuleId(req.getRuleId());
            productRel.setPdId(pdId);
            productRel.setTenantId(SecurityUtil.getUser().getTenantId());
            productRelList.add(productRel);
        }

        if (warningRuleProductRelMapper.batchAddWarningProducts(productRelList) > 0) {
            publishRuleChanged(existingRule, false);
            return BaseResult.ofSuccess();
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteWarningProduct(Long ruleId, Long pdId) {
        // 检查规则是否存在
        WmsInvWarningRule existingRule = warningRuleMapper.selectById(ruleId);
        if (existingRule == null) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        // 删除产品关联
        if (warningRuleProductRelMapper.deleteWarningProduct(ruleId, pdId) > 0) {
            publishRuleChanged(existingRule, false);
            return BaseResult.ofSuccess();
        } else {
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Override
    public BaseResult<Page<WmsInvWarningRuleRespVo.ProductInfo>> getProductsByRuleId(WmsInvWarningRuleProductsQueryReqVo req) {
        // 检查规则是否存在
        WmsInvWarningRule existingRule = warningRuleMapper.selectById(req.getRuleId());
        if (existingRule == null) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }

        // 创建分页对象
        Page<WmsInvWarningRuleRespVo.ProductInfo> page = new Page<>(req.getPageNum(), req.getPageSize());
        // 查询关联产品列表（分页）
        Page<WmsInvWarningRuleRespVo.ProductInfo> productPage = warningRuleProductRelMapper.queryProductsByRuleId(page, req.getRuleId());
        return BaseResult.ofSuccess(productPage);
    }

    @Override
    public BaseResult<WmsInvWarningChartResp> getWarningChart(Long ruleId) {
        // 参数校验
        if (Objects.isNull(ruleId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 查询规则信息
        WmsInvWarningRule rule = warningRuleMapper.selectById(ruleId);
        if (Objects.isNull(rule)) {
            return BaseResult.ofFail(WmsErrorCode.RULE_NOT_EXIST);
        }
        WmsInvWarningChartResp resp = new WmsInvWarningChartResp();
        resp.setRuleId(ruleId);
        resp.setRuleName(rule.getRuleName());
        resp.setMaxWarningStock(rule.getMaxWarningStock());
        resp.setMinWarningStock(rule.getMinWarningStock());
        // 按规则查询 ERP 当前预警结果，库存数量来源为最近成功 WMS 刷新
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<WmsInvWarningStatisticalDetailsVo> warningList =
                warningResultMapper.selectRuleWarningList(ruleId, simpleUser.getOrgId());
        if (CollUtil.isEmpty(warningList)) {
            resp.setProductList(new ArrayList<>());
            return BaseResult.ofSuccess(resp);
        }
        List<WmsInvWarningProductChartData> productChartDatas = new ArrayList<>(warningList.size());
        for (WmsInvWarningStatisticalDetailsVo warning : warningList) {
            WmsInvWarningProductChartData productChartData = new WmsInvWarningProductChartData();
            productChartData.setPdId(warning.getPdId());
            productChartData.setPdCnName(warning.getPdCnName());
            productChartData.setWarningLevel(warning.getWarningLevel());
            WmsInvWarningLevelTypeEnum levelTypeEnum = Objects.isNull(warning.getWarningLevel()) ? null
                    : WmsInvWarningLevelTypeEnum.getWarningLevelTypeByValue(warning.getWarningLevel());
            productChartData.setWarningLevelDesc(levelTypeEnum == null ? null : levelTypeEnum.getDesc());
            productChartData.setCurrentStock(warning.getCurrentStock());
            productChartData.setDiffAbs(warning.getDiffAbs());
            productChartDatas.add(productChartData);
        }
        resp.setProductList(productChartDatas);
        return BaseResult.ofSuccess(resp);
    }

    @Override
    public BaseResult<Object> checkInventoryWarning() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 获取所有启用的库存预警规则（仅处理 warningType=1）
        List<WmsInvWarningRule> enableRules = warningRuleMapper.queryAllEnableRules(simpleUser.getOrgId());
        if (CollUtil.isEmpty(enableRules)) {
            return BaseResult.ofSuccess();
        }
        // 逐规则刷新当前结果：任一规则刷新失败则本次整体失败，不覆盖旧结果
        for (WmsInvWarningRule rule : enableRules) {
            if (!Integer.valueOf(1).equals(rule.getWarningType())) {
                continue;
            }
            warningResultService.refreshRule(rule, simpleUser.getOrgId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 规则变更事务提交后维护可重建的当前结果。
     *
     * @param event 规则变更事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleRuleChanged(WmsInvWarningRuleChangedEvent event) {
        try {
            if (event.isDeleted()) {
                warningResultWriterService.deleteRuleResults(List.of(event.getRuleId()), event.getOrgId());
                return;
            }
            WmsInvWarningRule rule = warningRuleMapper.selectById(event.getRuleId());
            if (rule == null) {
                warningResultWriterService.deleteRuleResults(List.of(event.getRuleId()), event.getOrgId());
                return;
            }
            if (!Integer.valueOf(1).equals(rule.getIsEnable())) {
                warningResultWriterService.clearRuleTriggers(List.of(rule.getId()), rule.getOrgId());
                return;
            }
            warningResultService.refreshRule(rule, rule.getOrgId());
        } catch (Exception e) {
            // 规则事务已经提交，刷新失败只保留旧结果，不能让调用方误判规则保存失败。
            log.warn("库存预警规则[{}]变更后刷新当前结果失败", event.getRuleId(), e);
        }
    }

    /**
     * 发布规则变更事件，统一在事务提交后刷新当前结果。
     */
    private void publishRuleChanged(WmsInvWarningRule rule, boolean deleted) {
        eventPublisher.publishEvent(new WmsInvWarningRuleChangedEvent(rule.getId(), rule.getOrgId(), deleted));
    }

    @Override
    public List<WmsInvWarningRuleRespVo> queryEnableRulesAndProducts(WmsInvWarningStatisticalReq req) {
        return baseMapper.queryEnableRulesAndProducts(req);
    }


    /**
     * 设置预警规则的仓库信息
     *
     * @param ruleRespVo 预警规则响应对象
     */
    private void setWarningRuleWarehouseInfo(WmsInvWarningRuleRespVo ruleRespVo) {
        if (StrUtil.isBlank(ruleRespVo.getWarningWarehouseIds())) {
            // 如果仓库ID列表为空，设置为全部仓库
            WmsInvWarningRuleRespVo.WarehouseInfo warehouseInfo = new WmsInvWarningRuleRespVo.WarehouseInfo();
            warehouseInfo.setWarehouseId(-1L);
            warehouseInfo.setWarehouseName("全部");
            ruleRespVo.setWarningWarehouses(Collections.singletonList(warehouseInfo));
            return;
        }

        // 解析仓库ID列表
        List<Long> warehouseIdList = Arrays.stream(ruleRespVo.getWarningWarehouseIds().split(",")).map(Long::parseLong).toList();
        if (CollUtil.isEmpty(warehouseIdList)) {
            return;
        }

        // 查询仓库信息
        List<SysWarehouse> warehouseList = sysWarehouseService.listByIds(warehouseIdList);
        if (CollUtil.isEmpty(warehouseList)) {
            return;
        }

        // 转换为响应格式
        List<WmsInvWarningRuleRespVo.WarehouseInfo> warehouseInfoList = new ArrayList<>();
        for (SysWarehouse warehouse : warehouseList) {
            WmsInvWarningRuleRespVo.WarehouseInfo warehouseInfo = new WmsInvWarningRuleRespVo.WarehouseInfo();
            warehouseInfo.setWarehouseId(warehouse.getWarehouseId());
            warehouseInfo.setWarehouseName(warehouse.getWarehouseName());
            warehouseInfoList.add(warehouseInfo);
        }

        ruleRespVo.setWarningWarehouses(warehouseInfoList);
    }

    /**
     * 解析仓库IDs
     */
    private List<Long> parseWarehouseIds(String warehouseIdsStr) {
        if (StrUtil.isBlank(warehouseIdsStr)) {
            return null; // 空表示全量仓库
        }
        return Arrays.stream(warehouseIdsStr.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }


    @Override
    public void generateInventoryWarning(Long objectId, Date triggerTime) {
        log.info("定时任务-开始执行库存预警规则，规则ID：{}，触发时间：{}", objectId, triggerTime);
        // 查询并校验预警规则
        WmsInvWarningRule wmsInvWarningRule = baseMapper.getByIdForJob(objectId);
        if (wmsInvWarningRule == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long orgId = wmsInvWarningRule.getOrgId();
        Long tenantId = wmsInvWarningRule.getTenantId();
        // 判断系统设置中是否开启库存预警
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrgForJob(SysParamKeyEnum.IS_ENABLED_INVENTORY_WARNING.getParamKey(), orgId, tenantId);
        boolean openWarning = Objects.nonNull(paramSetting)
                ? Boolean.valueOf(paramSetting.getParamValue()) : Boolean.FALSE;
        // 获取提醒方式
        Integer remindType = wmsInvWarningRule.getRemindType();
        if (remindType == 1) {
            return;
        }
        List<Long> notifyUserIds = new ArrayList<>();

        // 定时通知前先从 WMS 刷新当前结果；失败时保留旧结果且跳过本次通知。
        try {
            warningResultService.refreshRule(wmsInvWarningRule, orgId);
        } catch (Exception e) {
            log.warn("定时任务-刷新库存预警规则[{}]失败，本次通知跳过", objectId, e);
            return;
        }
        if (Boolean.FALSE.equals(openWarning)) {
            log.info("定时任务-系统库存预警消息关闭，规则[{}]仍已刷新当前结果", objectId);
            return;
        }

        // 获取通知人
        if (extractNotifyUserIds(objectId, wmsInvWarningRule, notifyUserIds)) {
            return;
        }

        BigDecimal maxWarningStock = wmsInvWarningRule.getMaxWarningStock();
        BigDecimal minWarningStock = wmsInvWarningRule.getMinWarningStock();
        List<Long> maxList = new ArrayList<>();
        List<Long> minList = new ArrayList<>();
        List<WmsInvWarningStatisticalDetailsVo> currentResults = warningResultMapper
                .selectRuleWarningList(objectId, orgId);
        for (WmsInvWarningStatisticalDetailsVo result : currentResults) {
            WmsInvWarningLevelTypeEnum levelType = WmsInvWarningLevelTypeEnum
                    .getWarningLevelTypeByValue(result.getWarningLevel());
            if (levelType != null && levelType.getIsOver()) {
                maxList.add(result.getPdId());
            } else if (levelType != null) {
                minList.add(result.getPdId());
            }
        }
        // 库存统计日志
        log.info("定时任务-预警规则[{}]参与预警的产品数：{}，高库存产品数：{}，低库存产品数：{}",
                wmsInvWarningRule.getId(), currentResults.size(), maxList.size(), minList.size());

        // 邮件发送 or 消息推送
        if (CollUtil.isNotEmpty(maxList) || CollUtil.isNotEmpty(minList)) {
            // 获取通知方式并执行消息通知
            String notifyWay = wmsInvWarningRule.getNotifyWay();

            if (CharSequenceUtil.isNotBlank(notifyWay)) {
                List<String> notifyWayList = Arrays.stream(notifyWay.split(","))
                        .map(String::trim) // 去除空格
                        .filter(CharSequenceUtil::isNotBlank) // 过滤空字符串
                        .toList();

                // 消息通知（2 ）
                if (notifyWayList.contains("2")) {
                    // 发送站内消息 / 推送
                    log.info("定时任务，触发库存预警-消息通知，接收人：{}，触发时间：{}", notifyUserIds, LocalDateTime.now());
                    sendMessageNotification(wmsInvWarningRule.getId(), wmsInvWarningRule.getRuleName(), orgId,
                            wmsInvWarningRule.getTenantId(), notifyUserIds, maxList, maxWarningStock, minList, minWarningStock);
                }

                // 邮件通知（1）
                if (notifyWayList.contains("1")) {
                    // 发送邮件
                    // 获取通知人邮箱
                    List<String> userEmails = sysUserQueryService.getUserEmailByUserIds(notifyUserIds);
                    log.info("定时任务，触发库存预警-消息通知，收信邮箱：{}，触发时间：{}", userEmails, LocalDateTime.now());
                    if (CollUtil.isNotEmpty(userEmails)) {
                        if (emailConfig == null) {
                            log.error("定时任务-邮件配置未初始化，无法发送库存预警邮件");
                            return;
                        }
                        if (CharSequenceUtil.isBlank(emailConfig.getFrom())) {
                            log.error("定时任务-预警规则[{}]邮件发送失败：发件人邮箱未配置", wmsInvWarningRule.getId());
                            return;
                        }
                        if (CharSequenceUtil.isBlank(emailConfig.getReplayTo())) {
                            log.error("定时任务-预警规则[{}]邮件发送失败：回复邮箱未配置", wmsInvWarningRule.getId());
                            return;
                        }

                        Locale locale = UserLocaleContextHolder.getLocale();
                        String language = locale.getLanguage();
                        if (!maxList.isEmpty()) {
                            log.info("定时任务-预警规则[{}] 高库存预警触发，产品数量：{}", wmsInvWarningRule.getId(), maxList.size());
                            sendHighStockEmail(objectId, userEmails, language, wmsInvWarningRule.getRuleName(), maxList, maxWarningStock);
                        }

                        if (!minList.isEmpty()) {
                            log.info("定时任务-预警规则[{}] 低库存预警触发，产品数量：{}", wmsInvWarningRule.getId(), minList.size());
                            sendLowStockEmail(objectId, userEmails, language, wmsInvWarningRule.getRuleName(), minList, minWarningStock);
                        }
                    }
                }
            }
        }
    }

    private static boolean extractNotifyUserIds(Long objectId, WmsInvWarningRule wmsInvWarningRule, List<Long> notifyUserIds) {
        String notifyUserIdsStr = wmsInvWarningRule.getNotifyUserIds();
        if (CharSequenceUtil.isBlank(notifyUserIdsStr)) {
            return true;
        }
        for (String part : notifyUserIdsStr.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    notifyUserIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    log.warn("定时任务-预警规则[{}]解析用户id失败，非法的用户id：{}", objectId, trimmed);
                }
            }
        }
        if (CollUtil.isEmpty(notifyUserIds)) {
            log.warn("定时任务-预警规则[{}]无有效用户ID，无法执行预警通知", wmsInvWarningRule.getId());
            return true;
        }
        return false;
    }

    private static void sendMessageNotification(Long ruleId,
                                                String ruleName,
                                                Long orgId,
                                                Long tenantId,
                                                List<Long> notifyUserIds,
                                                List<Long> maxList,
                                                BigDecimal maxWarningStock,
                                                List<Long> minList,
                                                BigDecimal minWarningStock) {
        if (!maxList.isEmpty()) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(notifyUserIds);
            messagePushParam.setOrgId(orgId);
            messagePushParam.setTenantId(tenantId);
            // 消息模板
            String warningStockStr = maxWarningStock.stripTrailingZeros().toPlainString();
            warningStockStr = warningStockStr.replace(".0", "");

            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                    ruleName, maxList.size(), warningStockStr});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(ruleId,
                    BizSourceBillTypeEnum.WMS_INV_WARNING_RULE,
                    ruleName,
                    null));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.INV_HIGH_INVENTORY_BACKLOG_WARNING, messagePushParam);
        }

        if (!minList.isEmpty()) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(notifyUserIds);
            messagePushParam.setOrgId(orgId);
            messagePushParam.setTenantId(tenantId);
            // 消息模板
            String warningStockStr = minWarningStock.stripTrailingZeros().toPlainString();
            warningStockStr = warningStockStr.replace(".0", "");

            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                    ruleName, minList.size(), warningStockStr});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(ruleId,
                    BizSourceBillTypeEnum.WMS_INV_WARNING_RULE,
                    ruleName,
                    null));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.INV_LOW_INVENTORY_BACKLOG_WARNING, messagePushParam);
        }
    }

    private void sendLowStockEmail(Long objectId,
                                   List<String> userEmails,
                                   String language,
                                   String ruleName,
                                   List<Long> minList,
                                   BigDecimal minWarningStock) {
        try {
            MailAccount mailAccount = new NotifyMailAccount(emailConfig, passwordEncoder);
            Session session = MailUtil.getSession(mailAccount, false);

            // 前置校验：无收件人直接返回，避免无效循环
            if (org.springframework.util.CollectionUtils.isEmpty(userEmails)) {
                log.warn("预警规则[{}]低库存预警邮件无收件人，跳过发送", objectId);
                return;
            }

            int successCount = 0; // 成功发送数统计
            int failCount = 0;    // 失败发送数统计

            for (String userEmail : userEmails) {
                try {
                    MimeMessage message = new MimeMessage(session);
                    MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
                    helper.setFrom(emailConfig.getFrom());
                    helper.setTo(userEmail);
                    helper.setReplyTo(emailConfig.getReplayTo());

                    String warningStockStr = minWarningStock.stripTrailingZeros().toPlainString();
                    warningStockStr = warningStockStr.replace(".0", "");
                    if ("zh".equals(language)) {
                        helper.setSubject("低库存缺货预警");
                        String content = "<html><head><meta charset='UTF-8'></head><body>" + "【低库存缺货预警】当前规则【"
                                + ruleName + "】下，" + minList.size() + "个产品库存不足！低于 "
                                + warningStockStr + " 库存 ，请及时处理。" + "</body></html>";
                        helper.setText(content, true);
                    } else if ("en".equals(language)) {
                        helper.setSubject("Low Stock Shortage Alert");
                        String content = "<html><head><meta charset='UTF-8'></head><body>" + "[Low Stock Shortage Alert] Under the current rule ["
                                + ruleName + "]," + minList.size() + "products have insufficient stock! Below the "
                                + warningStockStr + " stock level.Please handle it promptly." + "</body></html>";
                        helper.setText(content, true);
                    }
                    Transport.send(message);
                    successCount++;
                } catch (MessagingException e) {
                    // 异常隔离：单邮箱失败不中断循环，单独打印报错日志
                    log.error("预警规则[{}]发件人[{}]向收件人[{}]发送低库存预警邮件失败，异常信息：{}", objectId, emailConfig.getFrom(), userEmail, e.getMessage(), e);
                    failCount++;
                }
            }
            // 统一打印发送结果，方便线上排查
            log.info("预警规则[{}]低库存预警邮件发送完成，总收件人：{}，成功：{}，失败：{}", objectId, userEmails.size(), successCount, failCount);
        } catch (Exception e) {
            log.error("预警规则[{}]低库存预警邮件发送初始化失败，异常信息：{}", objectId, e.getMessage(), e);
        }
    }

    private void sendHighStockEmail(Long objectId,
                                    List<String> userEmails,
                                    String language,
                                    String ruleName,
                                    List<Long> maxList,
                                    BigDecimal maxWarningStock) {
        try {
            MailAccount mailAccount = new NotifyMailAccount(emailConfig, passwordEncoder);
            Session session = MailUtil.getSession(mailAccount, false);
            // 前置校验：空列表直接返回，避免无效循环
            if (CollUtil.isEmpty(userEmails)) {
                log.warn("预警规则[{}]高库存预警邮件无收件人，跳过发送", objectId);
                return;
            }

            int successCount = 0; // 统计成功发送数
            int failCount = 0;    // 统计失败发送数
            for (String userEmail : userEmails) {
                try {
                    MimeMessage message = new MimeMessage(session);
                    MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
                    helper.setFrom(emailConfig.getFrom());
                    helper.setTo(userEmail);
                    helper.setReplyTo(emailConfig.getReplayTo());

                    String warningStockStr = maxWarningStock.stripTrailingZeros().toPlainString();
                    warningStockStr = warningStockStr.replace(".0", "");
                    if ("zh".equals(language)) {
                        helper.setSubject("高库存积压预警");
                        String highContent = "<html><head><meta charset='UTF-8'></head><body>" + "【高库存积压预警】当前规则【"
                                + ruleName + "】下，" + maxList.size() + "个产品库存积压！高于 "
                                + warningStockStr + " 库存 ，请及时处理。" + "</body></html>";
                        helper.setText(highContent, true);
                    } else if ("en".equals(language)) {
                        helper.setSubject("High Stock Overstock Alert");
                        String highContent = "<html><head><meta charset='UTF-8'></head><body>" + "[High Stock Overstock Alert] Under the current rule ["
                                + ruleName + "]," + maxList.size() + "products are overstocked! Above the "
                                + warningStockStr + " stock level.Please handle it promptly." + "</body></html>";
                        helper.setText(highContent, true);
                    }
                    Transport.send(message);
                    successCount++;

                } catch (MessagingException e) {
                    log.error("预警规则[{}]发件人[{}]向收件人[{}]发送高库存预警邮件失败，异常信息：{}", objectId, emailConfig.getFrom(), userEmail, e.getMessage(), e);
                    failCount++;
                }

            }
            log.info("预警规则[{}]高库存预警邮件发送完成，总收件人：{}，成功：{}，失败：{}", objectId, userEmails.size(), successCount, failCount);
        } catch (Exception e) {
            log.error("预警规则[{}]高库存预警邮件发送初始化失败，异常信息：{}", objectId, e.getMessage(), e);
        }
    }

    @Override
    public void realTimeInventoryWarning(List<WmsRealTimeWarningPdVo> warningPdVos) {
        log.info("库存变动，触发库存预警开始，产品id：{}，触发时间：{}", warningPdVos, LocalDateTime.now());
        if (CollUtil.isEmpty(warningPdVos)) {
            return;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.IS_ENABLED_INVENTORY_WARNING.getParamKey(), user.getOrgId());
        boolean openWarning = Objects.nonNull(paramSetting)
                ? Boolean.valueOf(paramSetting.getParamValue()) : Boolean.FALSE;

        Map<Long, List<WmsRealTimeWarningRuleVO>> groupingPdIdMap = getGroupingRuleMap(warningPdVos, user);
        if (groupingPdIdMap == null) {
            return;
        }
        List<WmsRealTimeWarningRuleVO> needWarningRules = filterNeedWarningRuls(warningPdVos, groupingPdIdMap);
        Map<Long, List<WmsRealTimeWarningRuleVO>> rulesById = needWarningRules.stream()
                .collect(Collectors.groupingBy(WmsRealTimeWarningRuleVO::getId));
        List<Long> changedPdIds = warningPdVos.stream().map(WmsRealTimeWarningPdVo::getPdId)
                .filter(Objects::nonNull).distinct().toList();
        for (Long ruleId : rulesById.keySet()) {
            WmsInvWarningRule rule = warningRuleMapper.selectById(ruleId);
            if (rule == null || !Integer.valueOf(1).equals(rule.getIsEnable())) {
                continue;
            }
            // 保持老逻辑的实时入口，但库存快照统一从 WMS 刷新后结果表读取。
            try {
                warningResultService.refreshRule(rule, rule.getOrgId());
            } catch (Exception e) {
                log.warn("实时刷新库存预警规则[{}]失败，本次通知跳过", ruleId, e);
                continue;
            }
            if (!openWarning) {
                continue;
            }

            List<Long> notifyUserIds = new ArrayList<>();
            if (checkNotifyUserIds(rule, notifyUserIds)) {
                continue;
            }
            List<Long> maxList = new ArrayList<>();
            List<Long> minList = new ArrayList<>();
            List<WmsInvWarningStatisticalDetailsVo> currentResults = warningResultMapper
                    .selectRuleWarningList(ruleId, rule.getOrgId());
            for (WmsInvWarningStatisticalDetailsVo result : currentResults) {
                if (!changedPdIds.contains(result.getPdId())) {
                    continue;
                }
                WmsInvWarningLevelTypeEnum levelType = WmsInvWarningLevelTypeEnum
                        .getWarningLevelTypeByValue(result.getWarningLevel());
                if (levelType != null && levelType.getIsOver()) {
                    maxList.add(result.getPdId());
                } else if (levelType != null) {
                    minList.add(result.getPdId());
                }
            }
            if (CollUtil.isNotEmpty(maxList) || CollUtil.isNotEmpty(minList)) {
                String notifyWay = rule.getNotifyWay();

                if (CharSequenceUtil.isNotBlank(notifyWay)) {
                    List<String> notifyWayList = Arrays.stream(notifyWay.split(","))
                            .map(String::trim) // 去除空格
                            .filter(CharSequenceUtil::isNotBlank) // 过滤空字符串
                            .toList();
                    // 消息通知（2 ）
                    if (notifyWayList.contains("2")) {
                        log.info("库存变动，触发库存预警-消息通知，接收人：{}，触发时间：{}", notifyUserIds, LocalDateTime.now());
                        // 发送站内消息 / 推送
                        sendMessageNotification(rule.getId(), rule.getRuleName(), rule.getOrgId(),
                                rule.getTenantId(), notifyUserIds, maxList, rule.getMaxWarningStock(),
                                minList, rule.getMinWarningStock());
                    }

                    // 邮件通知（1）
                    if (notifyWayList.contains("1")) {
                        // 发送邮件
                        // 获取通知人邮箱
                        List<String> userEmails = sysUserQueryService.getUserEmailByUserIds(notifyUserIds);
                        log.info("库存变动，触发邮件发送，接收人邮箱：{}，触发时间：{}", userEmails, LocalDateTime.now());
                        if (CollUtil.isNotEmpty(userEmails)) {
                            if (emailConfig == null) {
                                log.error("邮件配置未初始化，无法发送库存预警邮件");
                                continue;
                            }
                            if (CharSequenceUtil.isBlank(emailConfig.getFrom())) {
                                log.error("预警规则[{}]邮件发送失败：发件人邮箱未配置", rule.getId());
                                continue;
                            }
                            if (CharSequenceUtil.isBlank(emailConfig.getReplayTo())) {
                                log.error("预警规则[{}]邮件发送失败：回复邮箱未配置", rule.getId());
                                continue;
                            }

                            Locale locale = UserLocaleContextHolder.getLocale();
                            String language = locale.getLanguage();
                            if (!maxList.isEmpty()) {
                                sendHighStockEmail(rule.getId(), userEmails, language, rule.getRuleName(), maxList, rule.getMaxWarningStock());
                            }

                            if (!minList.isEmpty()) {
                                sendLowStockEmail(rule.getId(), userEmails, language, rule.getRuleName(), minList, rule.getMinWarningStock());
                            }
                        }
                    }
                }
            }
        }
        log.info("库存变动，触发库存预警结束，产品id：{}，结束时间：{}", warningPdVos, LocalDateTime.now());
    }

    @NotNull
    private static List<WmsRealTimeWarningRuleVO> filterNeedWarningRuls(List<WmsRealTimeWarningPdVo> warningPdVos, Map<Long, List<WmsRealTimeWarningRuleVO>> groupingPdIdMap) {
        List<WmsRealTimeWarningRuleVO> needWarningRules = new ArrayList<>();
        for (WmsRealTimeWarningPdVo warningPdVo : warningPdVos) {
            List<WmsRealTimeWarningRuleVO> currentPdWarningRules = filterUsedWarningRules(warningPdVo, groupingPdIdMap);
            if (currentPdWarningRules == null) {
                log.warn("产品[{}]在仓库{}下无启用的库存预警规则", warningPdVo.getPdId(), warningPdVo.getWarehouseId());
                continue;
            }
            needWarningRules.addAll(currentPdWarningRules);
        }
        return needWarningRules;
    }

    @Nullable
    private Map<Long, List<WmsRealTimeWarningRuleVO>> getGroupingRuleMap(List<WmsRealTimeWarningPdVo> warningPdVos, SecurityUserInfo user) {
        List<Long> pdIds = warningPdVos.stream().map(WmsRealTimeWarningPdVo::getPdId).filter(Objects::nonNull).toList();
        List<WmsRealTimeWarningRuleVO> allWarningRules = baseMapper.queryWarningRulesByPdIds(pdIds, user.getOrgId());
        if (CollUtil.isEmpty(allWarningRules)) {
            return null;
        }
        return allWarningRules.stream()
                .collect(Collectors.groupingBy(WmsRealTimeWarningRuleVO::getPdId));
    }

    @Nullable
    private static List<WmsRealTimeWarningRuleVO> filterUsedWarningRules(WmsRealTimeWarningPdVo warningPdVo,
                                                                         Map<Long, List<WmsRealTimeWarningRuleVO>> groupingPdIdMap) {
        Long currentPdId = warningPdVo.getPdId();
        Long currentWarehouseId = warningPdVo.getWarehouseId();

        if (currentPdId == null || currentWarehouseId == null) {
            return null;
        }
        // 第一步：获取当前产品的所有匹配规则
        List<WmsRealTimeWarningRuleVO> pdAllRules = groupingPdIdMap.get(currentPdId);
        if (CollUtil.isEmpty(pdAllRules)) {
            return null;
        }

        // 第二步：核心二次过滤（精准匹配「warning_warehouse_ids包含当前仓库ID」的规则）
        List<WmsRealTimeWarningRuleVO> needWarningRules = pdAllRules.stream()
                .filter(rule -> {
                    List<Long> warningWarehouseIds = new ArrayList<>();
                    String warningWarehouseIdsStr = rule.getWarningWarehouseIds();
                    if (CharSequenceUtil.isBlank(warningWarehouseIdsStr)) {
                        // 空仓库范围表示全部仓库，保持旧实时入口的语义。
                        return true;
                    }
                    for (String part : warningWarehouseIdsStr.split(",")) {
                        String trimmed = part.trim();
                        if (!trimmed.isEmpty()) {
                            try {
                                warningWarehouseIds.add(Long.parseLong(trimmed));
                            } catch (NumberFormatException e) {
                            }
                        }
                    }
                    if (CollUtil.isNotEmpty(warningWarehouseIds) && warningWarehouseIds.contains(currentWarehouseId)) {
                        return true;
                    }
                    return false;
                })
                .collect(Collectors.toList());
        // 过滤后无匹配规则，直接返回（和原逻辑一致）
        if (CollUtil.isEmpty(needWarningRules)) {
            return null;
        }
        return needWarningRules;
    }

    private static boolean checkNotifyUserIds(WmsInvWarningRule wmsInvWarningRule, List<Long> notifyUserIds) {
        // 获取通知人
        String notifyUserIdsStr = wmsInvWarningRule.getNotifyUserIds();
        if (CharSequenceUtil.isBlank(notifyUserIdsStr)) {
            return true;
        }

        for (String part : notifyUserIdsStr.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    notifyUserIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    log.warn("预警规则[{}]解析用户id失败，非法的用户id：{}", wmsInvWarningRule.getId(), trimmed);
                }
            }
        }
        if (CollUtil.isEmpty(notifyUserIds)) {
            log.warn("预警规则[{}]无有效用户ID，无法执行预警通知", wmsInvWarningRule.getId());
            return true;
        }
        return false;
    }

}
