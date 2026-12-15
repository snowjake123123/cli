package com.huake.erp.business.service.sale;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.service.change.BizSaleChangeQuantityService;
import com.huake.erp.business.service.change.SaleChangeQuantitySagaService;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.huake.erp.business.service.change.BizSaleChangeQuantityWriteService;
import com.huake.erp.wms.service.InvoiceOutboundQuantityRecordService;
import com.huake.erp.business.service.change.BizSaleChangeDownstreamService;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderProductVersion;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.sale.BizSaleOrderChangeMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.util.BeanJaversCompareUtil;
import com.huake.erp.business.util.BizOrderChangeUtil;
import com.huake.erp.business.util.JaversUtils;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseAdd;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.business.vo.req.sale.BizDomesticOrderChangeEditVo;
import com.huake.erp.business.vo.req.sale.BizExportOrderChangeEditVo;
import com.huake.erp.business.vo.req.sale.BizSaleChangeVersionInfoReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderChangeReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderVersionCompareReqVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizSaleOrderChangeListVo;
import com.huake.erp.business.vo.resp.sale.BizDomesticOrderChangeRespVo;
import com.huake.erp.business.vo.resp.sale.BizDomesticOrderVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizDomesticProductVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizExportOrderChangeRespVo;
import com.huake.erp.business.vo.resp.sale.BizExportOrderVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizExportProductVersionCompareRespVo;
import com.huake.erp.business.vo.resp.sale.BizSaleChangeVersionInfoVo;
import com.huake.erp.business.vo.resp.sale.BizSaleChangeVersionItemInfoVo;
import com.huake.erp.business.vo.resp.sale.BizSaleOrderBaseChangeVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.workflow.service.PcsProcessService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.javers.core.diff.Diff;
import org.javers.core.diff.changetype.ValueChange;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售变更单表 服务类
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizSaleOrderChangeService extends ServiceImpl<BizSaleOrderChangeMapper, BizSaleOrderChange> {

    @Resource
    private BizExportOrderBaseVersionService exportOrderBaseVersionService;
    @Resource
    private BizSaleChangeApprovalService saleChangeApprovalService;
    @Resource
    private BizSaleChangeQuantityService saleChangeQuantityService;
    @Resource
    private SaleChangeQuantitySagaService quantitySagaService;
    @Resource
    private BizSaleChangeQuantityGateService saleChangeQuantityGateService;
    @Resource
    private BizSaleChangeQuantityWriteService saleChangeQuantityWriteService;
    @Resource
    private InvoiceOutboundQuantityRecordService outboundQuantities;
    @Resource
    private BizSaleChangeDownstreamService saleChangeDownstreamService;
    @Lazy
    @Resource
    private BizDomesticOrderProductVersionService domesticProductVersions;
    @Lazy
    @Resource
    private BizExportOrderProductVersionService exportProductVersions;
    @Resource
    private BizExportOrderBaseChangeService exportOrderBaseChangeService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizDomesticOrderBaseVersionService domesticOrderBaseVersionService;
    @Resource
    private BizDomesticOrderBaseChangeService domesticOrderBaseChangeService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PcsProcessService processService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;
    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;
    @Resource
    private BizSupplyPlanService bizSupplyPlanService;

    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsDeclarationDocumentsService wmsDeclarationDocumentsService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;

    /**
     * 查询自身的代理对象，解决 AOP 生效问题
     */
    private BizSaleOrderChangeService getSelf() {
        return (BizSaleOrderChangeService) AopContext.currentProxy();
    }

    /**
     * 设置公共查询参数
     */
    private void setData(BizSaleOrderChangeReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
    }

    /**
     * 分页查询变更单列表
     */
    public Page<BizSaleOrderChangeListVo> getList(BizSaleOrderChangeReqVo reqVo) {
        setData(reqVo);
        Page<BizSaleOrderChangeListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.findList(page, reqVo);
    }

    /**
     * 变更人动态漏斗（分页）
     */
    public Page<SysUser> getChangePersonList(BizSaleOrderChangeReqVo reqVo) {
        setData(reqVo);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.getChangePersonList(page, reqVo);
    }

    /**
     * 制单人动态漏斗（分页）
     */
    public Page<SysUser> getSourcePreparedByList(BizSaleOrderChangeReqVo reqVo) {
        setData(reqVo);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.getSourcePreparedByList(page, reqVo);
    }

    /**
     * 保存出口订单变更单 (仅保存数据，不触发审批流)
     *
     * @param editVo 变更单编辑数据 (包含基础信息与版本变更明细)
     * @param lock   是否需要获取分布式锁
     * @return 销售变更单对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizSaleOrderChange> addExport(BizExportOrderChangeEditVo editVo, boolean lock) {
        holdChangeSource(editVo.getOrderChangeBase(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                editVo.getExportOrderVo().getBase().getId(), false);

        log.info("保存出口订单变更单，入参：{}", JSONObject.toJSONString(editVo));
        BizSaleOrderChange orderChange = editVo.getOrderChangeBase();
        Long sourceOrderId = orderChange.getSourceOrderId();
        BizSaleChangeReqVo diffResult = calculateExportDiff(sourceOrderId, editVo.getExportOrderVo());

        // 1. 校验出口单变更黑名单 (确保仅针对可变更的订单操作，且避免并发多个变更单)
        BaseResult<Object> blackListValidation = getSelf().afterExportBlackListValidation(sourceOrderId, false, diffResult, editVo);
        if (!blackListValidation.isSuccess()) {
            return BaseResult.ofFail(blackListValidation.getCode(), blackListValidation.getMsg());
        }

        // 2. 初始化变更单基本信息 (基于雪花算法生成唯一版本ID)
        long orderVersionId = IdWorker.getId();
        orderChange.setId(orderVersionId);
        orderChange.setSourceOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue()); // 13: 出口订单

        // 3. 尝试获取分布式锁 (防止同一原订单并发保存导致数据错乱)
        if (lock) {
            boolean tryLock = BizOrderChangeUtil.getLock(sourceOrderId);
            if (!tryLock) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39539);
            }
        }
        try {
            // 4. 创建订单变更单记录并保存对应的数据版本 (如产品、条款、信用证的快照)
            BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
            // 设置提交时汇率
            editVo.getExportOrderVo().getBase().setSubmitDateRate(exportOrderBase.getSubmitDateRate());
            // 生成变更单及版本数据
            BaseResult<Long> createResult;
            if (lock) {
                createResult = getSelf().createExportChangeOrderBySave(editVo);
            } else {
                createResult = getSelf().createExportChangeOrderBySubmit(editVo);
            }
            if (!createResult.isSuccess()) {
                return BaseResult.ofFail(createResult.getCode(), createResult.getMsg());
            }

            BizSaleOrderChange changeOrder = getExportChangeOrder(createResult.getData());

            // 5. 将变更中的状态同步给原订单，达到“冻结”效果，限制原订单的下游发货等操作
            freezeExportDownstream(sourceOrderId);

            return BaseResult.ofSuccess(changeOrder);
        } finally {
            // 6. 务必释放分布式锁，防止死锁
            if (lock) {
                BizOrderChangeUtil.releaseLock(sourceOrderId);
            }
        }
    }

    /**
     * 冻结出口订单及下游单据 (委托给 BizExportOrderBaseChangeService)
     */
    private void freezeExportDownstream(Long sourceOrderId) {
        exportOrderBaseChangeService.freezeDownstream(sourceOrderId);
    }

    /**
     * 解冻出口订单及下游单据 (委托给 BizExportOrderBaseChangeService)
     */
    public void unfreezeExportDownstream(Long sourceOrderId, Integer sourceOrderStatus) {
        exportOrderBaseChangeService.unfreezeDownstream(sourceOrderId, sourceOrderStatus);
    }

    /**
     * 查询出口订单变更单详情
     * <p>
     * 参考出口订单的 getOrderById 方法实现，从版本表中查询变更单的完整详情信息。
     * 包含：基础信息、产品信息（含图片和标签）、费用、交易信息、财务信息、收款计划等。
     * </p>
     *
     * @param id 变更单ID
     * @return 变更单详情
     */
    public BaseResult<BizExportOrderChangeRespVo> findByIdExport(Long id, boolean deepSearch) {
        BizSaleOrderChange changeOrder = getExportChangeOrder(id);
        // 变更单属于其它组织时按无数据处理，避免用其它组织的单号查看变更单
        if (!Objects.equals(changeOrder.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39560);
        }
        BizExportOrderChangeRespVo respVo = new BizExportOrderChangeRespVo();
        // 1. 构建变更单基础信息（包含操作权限判断）
        respVo.setOrderChangeBase(buildSaleOrderBaseChangeVo(changeOrder));

        // 2. 通过 versionId (即 changeOrder.getId()) 查询所有出口子表快照（含产品图片和标签等装饰信息）
        BizExportOrderDetailVo orderDetailVo = exportOrderBaseVersionService.getExportDetailByVersionIdWithDecorations(id, deepSearch);
        BeanUtil.copyProperties(orderDetailVo, respVo);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询内销订单变更单详情
     *
     * @param id 变更单ID
     * @return 变更单详情
     */
    public BaseResult<BizDomesticOrderChangeRespVo> findByIdDomestic(Long id, boolean deepSearch) {
        BizSaleOrderChange changeOrder = getExportChangeOrder(id);
        // 变更单属于其它组织时按无数据处理，避免用其它组织的单号查看变更单
        if (!Objects.equals(changeOrder.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39560);
        }
        BizDomesticOrderChangeRespVo respVo = new BizDomesticOrderChangeRespVo();
        respVo.setOrderChangeBase(buildSaleOrderBaseChangeVo(changeOrder));
        // 通过 versionId (即 changeOrder.getId()) 查询所有内销子表快照
        BizDomesticOrderDetailVo orderDetailVo = domesticOrderBaseVersionService.getDomesticDetailByVersionIdWithDecorations(id, deepSearch);
        BeanUtil.copyProperties(orderDetailVo, respVo);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 构造带有操作权限标记的订单变更基础信息VO
     *
     * @param changeOrder 订单变更PO
     * @param ignoredProperties 调用方无需返回的响应字段
     * @return 构造结果
     */
    private BizSaleOrderBaseChangeVo buildSaleOrderBaseChangeVo(BizSaleOrderChange changeOrder, String... ignoredProperties) {
        BizSaleOrderBaseChangeVo changeBaseVo = new BizSaleOrderBaseChangeVo();
        BeanUtils.copyProperties(changeOrder, changeBaseVo, ignoredProperties);

        // 设置操作权限：只有原制单人及上级、变更人及上级可编辑，否则只读
        boolean hasEditPermission = isHasEditPermission(changeOrder);
        changeBaseVo.setOperatePermission(hasEditPermission);
        quantitySagaService.fillProgress(changeOrder, changeBaseVo);
        return changeBaseVo;
    }

    public boolean isHasEditPermission(BizSaleOrderChange changeOrder) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        Long currentUserId = currentUser.getOriginalUser().getUserId();
        boolean hasEditPermission;
        if (Objects.equals(currentUserId, changeOrder.getSourcePreparedBy())
                || Objects.equals(currentUserId, changeOrder.getPreparedBy())) {
            // 本人是原制单人或变更人
            hasEditPermission = true;
        } else {
            // 判断当前用户是否为原制单人或变更人的上级（直属主管）
            Set<Long> subordinateIds = sysUserAuthScopeService.getScopeAsDirectionLeaderWithSub(
                    currentUser.getOriginalUser().getOrgId(), currentUserId);
            hasEditPermission = (changeOrder.getSourcePreparedBy() != null
                    && subordinateIds.contains(changeOrder.getSourcePreparedBy()))
                    || (changeOrder.getPreparedBy() != null
                    && subordinateIds.contains(changeOrder.getPreparedBy()));
        }
        return hasEditPermission;
    }

    /**
     * 查询销售变更操作记录跳转所需的权限信息。
     *
     * @param changeId 销售变更单主键
     * @return 销售变更基础权限信息
     */
    public BizSaleOrderBaseChangeVo hasPermission(Long changeId) {
        BizSaleOrderChange changeOrder = getExportChangeOrder(changeId);
        return buildSaleOrderBaseChangeVo(changeOrder, "sourceOrderId");
    }


    /**
     * 解冻内销订单及下游单据 (委托给 BizDomesticOrderBaseChangeService)
     */
    private void unfreezeDomesticDownstream(Long sourceOrderId, Integer sourceOrderStatus) {
        domesticOrderBaseChangeService.unfreezeDownstream(sourceOrderId, sourceOrderStatus);
    }

    /**
     * 保存内销订单变更单 (仅保存数据，不触发审批流)
     *
     * @param editVo 变更单编辑数据 (包含基础信息与版本变更明细)
     * @param lock   是否需要获取分布式锁
     * @return 销售变更单对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizSaleOrderChange> addDomestic(BizDomesticOrderChangeEditVo editVo, boolean lock) {
        holdChangeSource(editVo.getOrderChangeBase(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                editVo.getDomesticOrderVo().getOrderBase().getOrderId(), false);

        log.info("保存内销订单变更单，入参：{}", JSONObject.toJSONString(editVo));
        BizSaleOrderChange orderChange = editVo.getOrderChangeBase();
        Long sourceOrderId = orderChange.getSourceOrderId();
        BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(sourceOrderId);
        BizSaleChangeReqVo diffResult = calculateDomesticDiff(sourceOrderId, editVo.getDomesticOrderVo(), domesticOrderBase);

        // 1. 校验内销单变更黑名单 (确保仅针对可变更的订单操作，且避免并发多个变更单)
        BaseResult<Object> blackListValidation = getSelf().afterDomesticBlackListValidation(sourceOrderId, false, diffResult, editVo);
        if (!blackListValidation.isSuccess()) {
            return BaseResult.ofFail(blackListValidation.getCode(), blackListValidation.getMsg());
        }

        // 2. 初始化变更单基本信息 (基于雪花算法生成唯一版本ID)
        long orderVersionId = IdWorker.getId();
        orderChange.setId(orderVersionId);
        orderChange.setSourceOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()); // 14: 内销订单

        // 3. 尝试获取分布式锁 (防止同一原订单并发保存导致数据错乱)
        if (lock) {
            boolean tryLock = BizOrderChangeUtil.getLock(sourceOrderId);
            if (!tryLock) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39539);
            }
        }
        try {
            // 4. 创建订单变更单记录并保存对应的数据版本
            // 设置提交时汇率
            editVo.getDomesticOrderVo().getOrderBase().setSubmitDateRate(domesticOrderBase.getSubmitDateRate());
            // 生成变更单及版本数据
            BaseResult<Long> createResult;
            if (lock) {
                createResult = getSelf().createDomesticChangeOrderBySave(editVo);
            } else {
                createResult = getSelf().createDomesticChangeOrderBySubmit(editVo);
            }
            if (!createResult.isSuccess()) {
                return BaseResult.ofFail(createResult.getCode(), createResult.getMsg());
            }

            BizSaleOrderChange changeOrder = getExportChangeOrder(createResult.getData());

            // 5. 将变更中的状态同步给原订单，达到“冻结”效果
            domesticOrderBaseChangeService.freezeDownstream(sourceOrderId);

            return BaseResult.ofSuccess(changeOrder);
        } finally {
            // 6. 务必释放分布式锁，防止死锁
            if (lock) {
                BizOrderChangeUtil.releaseLock(sourceOrderId);
            }
        }
    }

    /**
     * 创建内销变更单及版本数据--提交
     * <p>参照采购/出口订单变更单创建逻辑，包含：版本号计算、变更编码生成、首次变更初始快照</p>
     *
     * @param editVo 变更明细
     * @return 变更单ID
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#editVo.orderChangeBase.id")
    public BaseResult<Long> createDomesticChangeOrderBySubmit(BizDomesticOrderChangeEditVo editVo) {
        return getSelf().createDomesticChangeOrder(editVo);
    }

    /**
     * 创建内销变更单及版本数据--提交
     * <p>参照采购/出口订单变更单创建逻辑，包含：版本号计算、变更编码生成、首次变更初始快照</p>
     *
     * @param editVo 变更明细
     * @return 变更单ID
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> createDomesticChangeOrderBySave(BizDomesticOrderChangeEditVo editVo) {
        return getSelf().createDomesticChangeOrder(editVo);
    }

    /**
     * 创建内销变更单及版本数据
     * <p>参照采购/出口订单变更单创建逻辑，包含：版本号计算、变更编码生成、首次变更初始快照</p>
     *
     * @param editVo 变更明细
     * @return 变更单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> createDomesticChangeOrder(BizDomesticOrderChangeEditVo editVo) {
        holdChangeSource(editVo.getOrderChangeBase(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                editVo.getDomesticOrderVo().getOrderBase().getOrderId(), false);

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizSaleOrderChange orderChangeVo = editVo.getOrderChangeBase();
        BizDomesticOrderAddReqVo domesticOrderVo = editVo.getDomesticOrderVo();
        BizDomesticOrderBaseAdd domesticBase = domesticOrderVo.getOrderBase();
        Long sourceOrderId = domesticBase.getOrderId();

        BizDomesticOrderBase domesticOrder = domesticOrderBaseService.checkAndGetOrder(sourceOrderId);

        // 1. 计算版本号和变更编码
        Integer nextVersion = getNextDomesticChangeOrderVersion(sourceOrderId);
        int changeCount = nextVersion - 1;
        if (changeCount > 99) {
            throw new ServiceException(BusinessCenterErrorCode.E39543);
        }
        String changeCode = String.format("%s-%02d", domesticOrder.getOrderCode(), changeCount);

        // 2. 构建变更单主记录
        BizSaleOrderChange saleOrderChange = BizSaleOrderChange.builder()
                .id(orderChangeVo.getId())
                .changeCode(changeCode)
                .changeTime(orderChangeVo.getChangeTime())
                .sourceOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                .sourceOrderId(sourceOrderId)
                .sourceOrderCode(domesticOrder.getOrderCode())
                .sourceOrderStatus(domesticOrder.getOrderStatus())
                .orderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue())
                .sourcePreparedBy(domesticOrder.getPreparedBy())
                .sourcePreparedName(domesticOrder.getPreparedName())
                .flowState(PcsFlowStateEnum.NONE_COMMIT.getCode())
                .instanceId(orderChangeVo.getInstanceId())
                .changeReason(orderChangeVo.getChangeReason())
                .preparedBy(user.getUserId())
                .preparedName(user.getRealName())
                .createName(user.getRealName())
                .customerId(domesticOrder.getCustomerId())
                .originalCustomerId(domesticOrder.getOriginalCustomerId())
                .customerCode(domesticOrder.getCustomerCode())
                .customerName(domesticOrder.getCustomerName())
                .isInitVersion(false)
                .version(nextVersion)
                .orgId(user.getOrgId())
                .build();
        baseMapper.insert(saleOrderChange);

        // 3. 首次变更时，先快照原始订单状态作为 version 1
        Long originalVersionId = null;
        if (nextVersion == 2) {
            originalVersionId = IdWorker.getId();
            BizSaleOrderChange firstChange = new BizSaleOrderChange();
            BeanUtils.copyProperties(saleOrderChange, firstChange);
            firstChange.setChangeCode(domesticOrder.getOrderCode());
            firstChange.setVersion(1);
            firstChange.setIsInitVersion(true);
            firstChange.setId(originalVersionId);
            baseMapper.insert(firstChange);
        }

        // 4. 保存订单历史版本到版本表集合中
        Long id = saleOrderChange.getId();
        Integer version = saleOrderChange.getVersion();
        domesticOrderBaseVersionService.saveChangeVersion(id, version, originalVersionId, sourceOrderId, editVo, domesticOrder);
        return BaseResult.ofSuccess(saleOrderChange.getId());
    }

    /**
     * 提交出口订单变更单 (将变更推送入审批流)
     *
     * @param editVo 变更单编辑VO
     * @return 销售变更单对象
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#editVo.orderChangeBase.id")
    public BaseResult<BizSaleOrderChange> submitExport(BizExportOrderChangeEditVo editVo) {
        BizSaleOrderChange lockedChange = holdChangeSource(editVo.getOrderChangeBase(),
                BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), editVo.getExportOrderVo().getBase().getId(), true);

        log.info("提交出口订单变更单，入参：{}", JSONObject.toJSONString(editVo));
        BizSaleOrderChange orderChange = editVo.getOrderChangeBase();
        BizExportOrderUpsertVo exportOrderVo = editVo.getExportOrderVo();
        Long sourceOrderId = exportOrderVo.getBase().getId();
        Long orderChangeId = orderChange.getId();

        // 校验订单金额不能小于0
        BigDecimal totalOrderAmount = exportOrderVo.getBase().getTotalOrderAmount();
        if (totalOrderAmount != null && totalOrderAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }

        // 1. 提交前抢锁
        boolean tryLock = BizOrderChangeUtil.getLock(sourceOrderId);
        if (!tryLock) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39539);
        }
        try {
            // 2. 判断是否是新建直接提交 (无ID或未入库)
            if (BizCommonCheckUtils.isNewOrder(orderChangeId)) {
                // 如果是新单流转，先执行保存逻辑
                BaseResult<BizSaleOrderChange> baseResult = getSelf().addExport(editVo, false);
                if (!baseResult.isSuccess()) {
                    return baseResult;
                }
                orderChange = baseResult.getData();
            } else {
                // 如果是已有草稿单提交，继承原有的流程实例ID
                Long instanceId = orderChange.getInstanceId();
                orderChange = lockedChange;
                orderChange.setInstanceId(instanceId);
                BizSaleChangeReqVo diffResult = calculateExportDiffFromVersion(orderChangeId, sourceOrderId);

                // 判断是否仍满足发起变更的条件
                BaseResult<Object> blackListValidation = getSelf().afterExportBlackListValidation(sourceOrderId, true, diffResult, editVo);
                if (!blackListValidation.isSuccess()) {
                    return BaseResult.ofFail(blackListValidation.getCode(), blackListValidation.getMsg());
                }
                // 计算并更新本位币相关字段
                exportOrderBaseVersionService.calcAndUpdateExportBaseCurrentAmount(exportOrderVo, orderChangeId);
            }

            // 3. 更新变更记录的状态和流转标识
            orderChange.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue()); // 变更单本身设为执行中
            orderChange.setFlowState(PcsFlowStateEnum.PENDING.getCode());      // 设为待审批
            orderChange.setSubmitTime(new Date());                             // 记录提单时间
            baseMapper.updateById(orderChange);

            // 4. 发起微服务流程 (注册触发器)
            processOperation.createProcess(getPcsSubmitParam(orderChange))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedExportOrderChange)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectedExportOrderChange)
                    .setStateColumn(BizSaleOrderChange::getFlowState)
                    .start();

            return BaseResult.ofSuccess();
        } finally {
            // 5. 释放锁
            BizOrderChangeUtil.releaseLock(sourceOrderId);
        }
    }

    /**
     * 提交内销订单变更单 (将变更推送入审批流)
     *
     * @param editVo 变更单编辑VO
     * @return 销售变更单对象
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#editVo.orderChangeBase.id")
    public BaseResult<BizSaleOrderChange> submitDomestic(BizDomesticOrderChangeEditVo editVo) {
        BizSaleOrderChange lockedChange = holdChangeSource(editVo.getOrderChangeBase(),
                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), editVo.getDomesticOrderVo().getOrderBase().getOrderId(), true);

        log.info("提交内销订单变更单，入参：{}", JSONObject.toJSONString(editVo));
        BizSaleOrderChange orderChange = editVo.getOrderChangeBase();
        BizDomesticOrderAddReqVo domesticOrderVo = editVo.getDomesticOrderVo();
        Long sourceOrderId = domesticOrderVo.getOrderBase().getOrderId();
        Long orderChangeId = orderChange.getId();

        // 校验订单金额不能小于0
        BigDecimal totalOrderAmount = domesticOrderVo.getOrderBase().getTotalOrderAmount();
        if (totalOrderAmount != null && totalOrderAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }

        // 1. 提交前抢锁
        boolean tryLock = BizOrderChangeUtil.getLock(sourceOrderId);
        if (!tryLock) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39539);
        }
        try {
            // 2. 判断是否是新建直接提交
            if (BizCommonCheckUtils.isNewOrder(orderChangeId)) {
                BaseResult<BizSaleOrderChange> baseResult = getSelf().addDomestic(editVo, false);
                if (!baseResult.isSuccess()) {
                    return baseResult;
                }
                orderChange = baseResult.getData();
            } else {
                Long instanceId = orderChange.getInstanceId();
                orderChange = lockedChange;
                orderChange.setInstanceId(instanceId);
                BizSaleChangeReqVo diffResult = calculateDomesticDiffFromVersion(orderChangeId, sourceOrderId);

                BaseResult<Object> blackListValidation = getSelf().afterDomesticBlackListValidation(sourceOrderId, true, diffResult, editVo);
                if (!blackListValidation.isSuccess()) {
                    return BaseResult.ofFail(blackListValidation.getCode(), blackListValidation.getMsg());
                }
                // 计算并更新本位币相关字段
                domesticOrderBaseVersionService.calcAndUpdateDomesticBaseCurrentAmount(domesticOrderVo, orderChangeId);
            }

            // 3. 更新流转状态
            orderChange.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
            orderChange.setFlowState(PcsFlowStateEnum.PENDING.getCode());
            orderChange.setSubmitTime(new Date());
            baseMapper.updateById(orderChange);

            // 4. 发起流程
            processOperation.createProcess(getPcsSubmitParam(orderChange))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedDomesticOrderChange)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectedDomesticOrderChange)
                    .setStateColumn(BizSaleOrderChange::getFlowState)
                    .start();

            return BaseResult.ofSuccess();
        } finally {
            BizOrderChangeUtil.releaseLock(sourceOrderId);
        }
    }


    /**
     * 创建出口变更单及版本数据--提交
     * <p>参照采购/出口订单变更单创建逻辑，包含：版本号计算、变更编码生成、首次变更初始快照</p>
     *
     * @param editVo 变更明细
     * @return 变更单ID
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#editVo.orderChangeBase.id")
    public BaseResult<Long> createExportChangeOrderBySubmit(BizExportOrderChangeEditVo editVo) {
        return getSelf().createExportChangeOrder(editVo);
    }

    /**
     * 创建出口变更单及版本数据--提交
     * <p>参照采购/出口订单变更单创建逻辑，包含：版本号计算、变更编码生成、首次变更初始快照</p>
     *
     * @param editVo 变更明细
     * @return 变更单ID
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> createExportChangeOrderBySave(BizExportOrderChangeEditVo editVo) {
        return getSelf().createExportChangeOrder(editVo);
    }


    /**
     * 创建出口订单变更单及保存版本
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> createExportChangeOrder(BizExportOrderChangeEditVo editVo) {
        holdChangeSource(editVo.getOrderChangeBase(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                editVo.getExportOrderVo().getBase().getId(), false);

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizSaleOrderChange orderChangeVo = editVo.getOrderChangeBase();
        BizExportOrderUpsertVo exportOrderVo = editVo.getExportOrderVo();
        BizExportOrderBase exportBase = exportOrderVo.getBase();

        Integer nextVersion = getNextExportChangeOrderVersion(exportBase.getId());
        int changeCount = nextVersion - 1;
        if (changeCount > 99) {
            throw new ServiceException(BusinessCenterErrorCode.E39543);
        }
        String changeCode = String.format("%s-%02d", exportBase.getCode(), changeCount);

        BizSaleOrderChange saleOrderChange = BizSaleOrderChange.builder()
                .id(orderChangeVo.getId())
                .changeCode(changeCode)
                .changeTime(orderChangeVo.getChangeTime())
                .sourceOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                .sourceOrderId(exportBase.getId())
                .sourceOrderCode(exportBase.getCode())
                .sourceOrderStatus(exportBase.getDocumentStatus())
                .orderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue())
                .sourcePreparedBy(exportBase.getPreparedBy())
                .sourcePreparedName(exportBase.getPreparedName())
                .flowState(PcsFlowStateEnum.NONE_COMMIT.getCode())
                .instanceId(orderChangeVo.getInstanceId())
                .changeReason(orderChangeVo.getChangeReason())
                .preparedBy(user.getUserId())
                .preparedName(user.getRealName())
                .createName(user.getRealName())
                .customerId(exportBase.getCustomerId())
                .originalCustomerId(exportBase.getOriginalCustomerId())
                .customerCode(exportBase.getCustomerCode())
                .customerName(exportBase.getCustomerName())
                .isInitVersion(false)
                .version(nextVersion)
                .orgId(user.getOrgId())
                .build();
        baseMapper.insert(saleOrderChange);

        Long originalVersionId = null;
        if (nextVersion == 2) {
            // 首次变更时，先快照原始订单状态作为 version 1
            originalVersionId = IdWorker.getId();
            BizSaleOrderChange firstChange = BeanUtil.copyProperties(saleOrderChange, BizSaleOrderChange.class);
            firstChange.setChangeCode(exportBase.getCode());
            firstChange.setVersion(1);
            firstChange.setIsInitVersion(true);
            firstChange.setId(originalVersionId);
            baseMapper.insert(firstChange);
        }

        // 保存订单历史版本到版本表集合中
        Long id = saleOrderChange.getId();
        Integer version = saleOrderChange.getVersion();
        exportOrderBaseVersionService.saveChangeVersion(id, version, originalVersionId, orderChangeVo.getSourceOrderId(), exportOrderVo, exportBase);
        return BaseResult.ofSuccess(saleOrderChange.getId());
    }

    /**
     * 请求中的销售订单类型和ID必须与正式单一致；取得锁后重新读取已有草稿，防止较早发出的保存请求覆盖已通过的审批。
     */
    private BizSaleOrderChange holdChangeSource(BizSaleOrderChange requested, Integer saleType, Long saleId, boolean checkDraft) {
        if (requested == null || !JHLongUtil.isNotNullOrZero(saleId)
                || !Objects.equals(saleId, requested.getSourceOrderId())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, saleId, "变更来源与正式销售不一致");
        }
        saleChangeQuantityGateService.holdSales(List.of(saleId));
        if (!checkDraft || BizCommonCheckUtils.isNewOrder(requested.getId())) {
            return null;
        }
        BizSaleOrderChange current = baseMapper.selectOne(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getId, requested.getId())
                .eq(BizSaleOrderChange::getOrgId, SecurityUtil.getSimpleUser().getOrgId()).last("FOR UPDATE"));
        if (current == null || !Objects.equals(saleId, current.getSourceOrderId())
                || !Objects.equals(saleType, current.getSourceOrderType())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, requested.getId(), "草稿销售来源不符");
        }
        if (!Objects.equals(current.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                || Objects.equals(current.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED);
        }
        return current;
    }

    /**
     * 撤回或删除前，取得销售订单锁并重新查询状态；不能用等待锁之前的旧状态解冻已通过审批的销售订单。
     */
    private BizSaleOrderChange lockExistingChange(Long id) {
        BizSaleOrderChange original = getExportChangeOrder(id);
        saleChangeQuantityGateService.holdSales(List.of(original.getSourceOrderId()));
        BizSaleOrderChange current = baseMapper.selectOne(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getId, id)
                .eq(BizSaleOrderChange::getOrgId, SecurityUtil.getSimpleUser().getOrgId()).last("FOR UPDATE"));
        if (current == null || !Objects.equals(original.getSourceOrderId(), current.getSourceOrderId())
                || !Objects.equals(original.getSourceOrderType(), current.getSourceOrderType())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, id, "变更单来源已变化");
        }
        return current;
    }

    private Integer getNextExportChangeOrderVersion(Long orderId) {
        List<BizSaleOrderChange> orderChanges = baseMapper.selectList(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                .eq(BizSaleOrderChange::getSourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
        if (CollUtil.isEmpty(orderChanges)) {
            return 2;
        }
        Integer nextVersion = orderChanges.stream().map(BizSaleOrderChange::getVersion).max(Integer::compareTo).orElse(0);
        return nextVersion + 1;
    }

    /**
     * 获取内销订单下一个变更版本号
     */
    private Integer getNextDomesticChangeOrderVersion(Long orderId) {
        List<BizSaleOrderChange> orderChanges = baseMapper.selectList(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                .eq(BizSaleOrderChange::getSourceOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()));
        if (CollUtil.isEmpty(orderChanges)) {
            return 2;
        }
        Integer nextVersion = orderChanges.stream().map(BizSaleOrderChange::getVersion).max(Integer::compareTo).orElse(0);
        return nextVersion + 1;
    }

    private BizSaleOrderChange getExportChangeOrder(Long id) {
        BizSaleOrderChange orderChange = baseMapper.selectById(id);
        if (ObjectUtil.isNull(orderChange)) {
            throw new ServiceException(BusinessCenterErrorCode.E39560);
        }
        return orderChange;
    }

    /**
     * 构建流程提交参数 (根据变更单的 sourceOrderType 动态设置 BillType)
     */
    private PcsSubmitParam getPcsSubmitParam(BizSaleOrderChange orderChange) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(orderChange.getInstanceId());
        param.setFormId(orderChange.getId());
        param.setFormCode(orderChange.getChangeCode());
        param.setPreparedBy(orderChange.getPreparedBy());
        param.setPreparedName(orderChange.getPreparedName());
        param.setSourceBillType(orderChange.getSourceOrderType());
        param.setBillDate(orderChange.getCreateTime());
        param.setBillType(BizSourceBillTypeEnum.SALE_CHANGE_ORDER.getValue());
        param.setBizFormData(orderChange);
        return param;
    }

    /**
     * 出口订单变更审核驳回处理逻辑
     *
     * @param formId 变更单ID
     * @return 业务流转事件结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectedExportOrderChange(Long formId) {
        return saleChangeApprovalService.reject(formId);
    }

    /**
     * 出口订单变更审核通过处理逻辑
     *
     * @param formId 变更单ID
     * @return 业务流转事件结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedExportOrderChange(Long formId) {
        return saleChangeApprovalService.approve(formId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
    }

    /**
     * 从当前正式单和完整服务器版本计算差异，不接受客户端声明的变更类型。
     *
     * @param change 已核验来源及权限的变更单
     * @return 完整合同差异
     */
    public BizSaleChangeReqVo calculateCurrentVersionDiff(BizSaleOrderChange change) {
        return Objects.equals(change.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                ? calculateExportDiffFromVersion(change.getId(), change.getSourceOrderId())
                : calculateDomesticDiffFromVersion(change.getId(), change.getSourceOrderId());
    }

    /**
     * 审批时取得销售订单锁后，重新读取提交版本和当前正式合同，避免使用等待锁之前的旧数据。
     *
     * @param change 已核实的当前审批单
     * @return 服务端计算的完整差异
     */
    public BizSaleChangeReqVo calculateApprovalDiff(BizSaleOrderChange change) {
        log.debug("比较审批版本与当前正式合同，changeId={}", change.getId());
        Long saleId = change.getSourceOrderId();
        // 免审会在提交事务中立即调用审批回调；先读取本事务尚未提交的版本，再挂起事务查询正式合同。
        if (Objects.equals(change.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderDetailVo version = exportOrderBaseVersionService.getExportDetailByVersionId(change.getId());
            List<BizExportOrderProduct> products = mergeExportVersionProducts(change.getId(),
                    exportOrderProductService.getProductDetailListByOrderId(saleId), version.getProducts());
            return getSelf().calculateExportApprovalDiff(saleId,
                    BeanUtil.copyProperties(version.getBase(), BizExportOrderBase.class), products, version.getCosts());
        }
        BizDomesticOrderDetailVo version = domesticOrderBaseVersionService.getDomesticDetailByVersionId(change.getId());
        List<BizDomesticOrderProduct> products = mergeDomesticVersionProducts(change.getId(),
                domesticOrderProductService.getProductDetailListByOrderId(saleId), version.getOrderProducts());
        return getSelf().calculateDomesticApprovalDiff(saleId,
                BeanUtil.copyProperties(version.getOrderBase(), BizDomesticOrderBase.class), products, version.getOrderCosts());
    }

    /**
     * 先在当前事务读取出口变更版本，再独立查询正式订单的最新合同数据进行比较，避免使用旧事务快照。
     *
     * @param saleId 已核对的原销售订单ID
     * @param target 审批版本中的销售合同基本信息
     * @param products 已对应到原销售产品行ID的版本产品
     * @param costs 版本费用
     * @return 基于最新正式合同的差异
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public BizSaleChangeReqVo calculateExportApprovalDiff(Long saleId, BizExportOrderBase target,
                                                         List<BizExportOrderProduct> products, List<BizCost> costs) {
        return buildExportDiffResult(saleId, exportOrderBaseService.checkAndGetOrder(saleId), target,
                exportOrderProductService.getProductDetailListByOrderId(saleId), products,
                bizCostService.getCostListByBillId(saleId), costs == null ? List.of() : costs);
    }

    /**
     * 先在当前事务读取内销变更版本，再独立查询正式订单的最新合同数据进行比较，避免使用旧事务快照。
     *
     * @param saleId 已核对的原销售订单ID
     * @param target 审批版本中的销售合同基本信息
     * @param products 已对应到原销售产品行ID的版本产品
     * @param costs 版本费用
     * @return 基于最新正式合同的差异
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED, readOnly = true)
    public BizSaleChangeReqVo calculateDomesticApprovalDiff(Long saleId, BizDomesticOrderBase target,
                                                           List<BizDomesticOrderProduct> products, List<BizCost> costs) {
        return buildDomesticDiffResult(saleId, domesticOrderBaseService.checkAndGetOrder(saleId), target,
                domesticOrderProductService.getProductDetailListByOrderId(saleId), products,
                bizCostService.getCostListByBillId(saleId), costs == null ? List.of() : costs);
    }

    /**
     * 局部保存完成后读取完整版本校验；失败回滚本次局部写入。
     *
     * @param versionId 当前已通过编辑鉴权的变更版本
     */
    public void validateQuantityVersion(Long versionId) {
        BizSaleOrderChange change = getExportChangeOrder(versionId);
        saleChangeQuantityService.prepare(calculateCurrentVersionDiff(change));
    }

    /**
     * 在最后一次本地事务中，一起保存数量、合同、财务数据、消息和变更完成状态。
     *
     * @param change 已按原状态校验通过的销售变更审批版本
     * @param diff 审批通过时保存的完整合同差异
     * @param execution 数量方案；纯金额变更为空
     * @param sagaId 当前内部处理任务ID，直接在本地事务完成时为空
     */
    public void completeQuantityChange(BizSaleOrderChange change, BizSaleChangeReqVo diff,
                                       SaleChangeQuantityExecution execution, Long sagaId) {
        // 1. 所需WMS操作已成功，本事务内解冻销售订单并写入已保存的最终数量。
        Long saleId = change.getSourceOrderId();
        saleChangeQuantityGateService.rejectActiveSales(List.of(saleId), sagaId);
        if (execution != null) {
            saleChangeQuantityWriteService.apply(execution);
        }
        boolean export = Objects.equals(change.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        if (export) {
            unfreezeExportDownstream(saleId, change.getSourceOrderStatus());
            exportOrderBaseVersionService.applyVersionToOrder(change.getId(), saleId);
        } else {
            unfreezeDomesticDownstream(saleId, change.getSourceOrderStatus());
            domesticOrderBaseVersionService.applyVersionToOrder(change.getId(), saleId);
        }
        BizOrderChangeParamVo param = BizOrderChangeParamVo.convertBySale(change, change.getSourceOrderType());
        if (execution != null) {
            outboundQuantities.applyBackfill(execution.facts().outboundBackfills(), SecurityUtil.getSimpleUser().getOrgId());
        }
        List<MessagePushParamVo> messages = saleChangeDownstreamService.apply(diff, execution, param, sagaId);
        // 2. 保留原财务处理，不再调用会冲销整张销售单供货和出运的旧方法。
        messages.addAll(export ? exportOrderBaseChangeService.applyFinancialChange(saleId, param, diff)
                : domesticOrderBaseChangeService.applyFinancialChange(saleId, param, diff));
        bizSupplyPlanService.recomputeSaleOrderReceiptAfterChange(saleId, change.getSourceOrderType());
        if (diff.getChangeTypes().contains(BizChangeTypeEnum.CHANGE_PD_PACKAGE.getType())) {
            handlerPackageChangeRelation(saleId, change.getSourceOrderType());
        }
        if (export) {
            handlerDeclarationDocumentMessage(messages, param);
        }
        updateChangeOrderOnApproval(change.getId(), change);
        // 消息持久化加入当前事务，即时推送由消息服务提交后执行。
        pushChangeApproveMsg(deduplicateMessages(change.getId(), messages));
        log.info("销售变更的数量、合同及相关单据更新全部完成，changeId={}，saleId={}，sagaId={}", change.getId(), saleId, sagaId);
    }

    private void handlerPackageChangeRelation(Long sourceOrderId, Integer sourceOrderType) {
        Map<String, Long> pdSpuMap = new HashMap<>();
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            // 获取出口订单所有产品信息
            List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.list(new LambdaQueryWrapper<BizExportOrderProduct>()
                    .eq(BizExportOrderProduct::getExportOdId, sourceOrderId));
            for (BizExportOrderProduct exportPd : exportOrderProducts) {
                if (exportPd.getPackageSnapshotId() != null) {
                    Long orderId = exportPd.getExportOdId();
                    Long spuSnapshotId = exportPd.getSpuSnapshotId();

                    String join = CharSequenceUtil.join(":", orderId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), spuSnapshotId);
                    pdSpuMap.put(join, exportPd.getPackageSnapshotId());
                }
            }
        }
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<BizDomesticOrderProduct> domesticOrderProducts = domesticOrderProductService.list(new LambdaQueryWrapper<BizDomesticOrderProduct>()
                    .eq(BizDomesticOrderProduct::getOrderId, sourceOrderId));
            for (BizDomesticOrderProduct domesticPd : domesticOrderProducts) {
                if (ObjectUtil.isNotNull(domesticPd.getPackageSnapshotId())) {
                    Long orderId = domesticPd.getOrderId();
                    Long spuSnapshotId = domesticPd.getSpuSnapshotId();

                    String join = CharSequenceUtil.join(":", orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), spuSnapshotId);
                    pdSpuMap.put(join, domesticPd.getPackageSnapshotId());
                }
            }
        }

        // 处理拣配包装单相关逻辑
        List<WmsPackingProduct> hitPackingProducts = wmsPackingBaseService.getPackingProductWithSaleOrderId(sourceOrderId, sourceOrderType);
        if (CollUtil.isNotEmpty(hitPackingProducts)) {
            for (WmsPackingProduct productInfo : hitPackingProducts) {
                String join = CharSequenceUtil.join(":", productInfo.getSaleOrderId(), productInfo.getSaleOrderType(), productInfo.getSpuSnapshotId());
                productInfo.setPackageSnapshotId(pdSpuMap.getOrDefault(join, null));
            }
            wmsPackingBaseService.updateProducts(hitPackingProducts);
        }

        // 处理报关单相关逻辑
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<WmsDeclarationDocumentsProduct> hitDocumentProducts = wmsDeclarationDocumentsService.getDocumentProductsWithSaleOrderId(sourceOrderId);
            if (CollUtil.isNotEmpty(hitDocumentProducts)) {
                for (WmsDeclarationDocumentsProduct productInfo : hitDocumentProducts) {
                    String join = CharSequenceUtil.join(":", productInfo.getSourceSalesOrderId(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), productInfo.getSpuSnapshotId());
                    productInfo.setPackageSnapshotId(pdSpuMap.getOrDefault(join, null));
                }
                wmsDeclarationDocumentsService.updateProducts(hitDocumentProducts);
            }
        }

        // 出库单
        List<WmsOutboundDeliveryProduct> outboundProducts = wmsOutboundDeliveryBaseService.getOutboundProductsWithSaleOrderId(sourceOrderId, sourceOrderType);
        if (CollUtil.isNotEmpty(outboundProducts)) {
            for (WmsOutboundDeliveryProduct productInfo : outboundProducts) {
                String join = CharSequenceUtil.join(":", productInfo.getSaleOrderId(), productInfo.getSaleOrderType(), productInfo.getSpuSnapshotId());
                productInfo.setPackageSnapshotId(pdSpuMap.getOrDefault(join, null));
            }
            wmsOutboundDeliveryBaseService.updateProducts(outboundProducts);
        }
    }

    private void handlerDeclarationDocumentMessage(List<MessagePushParamVo> pushList, BizOrderChangeParamVo param) {
        Set<WmsDeclarationDocumentsBase> deletedDocuments = param.getDeletedDocuments();
        if (CollUtil.isNotEmpty(deletedDocuments)) {
            Map<Long, List<WmsDeclarationDocumentsBase>> applicationCancelMap = deletedDocuments.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsBase::getCreateBy));
            List<MessagePushParamVo> messageDelPush = MessageChangeUtil.getMessageDelPush(param, applicationCancelMap,
                    WmsDeclarationDocumentsBase::getDocumentCode, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS);
            pushList.addAll(messageDelPush);
        }
        Set<WmsDeclarationDocumentsBase> changedDocuments = param.getChangedDocuments();
        if (CollUtil.isNotEmpty(changedDocuments)) {
            Map<Long, List<WmsDeclarationDocumentsBase>> applicationCancelMap = changedDocuments.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsBase::getCreateBy));
            List<MessagePushParamVo> messageDelPush = MessageChangeUtil.getMessageChangePush(param, applicationCancelMap, WmsDeclarationDocumentsBase::getDocumentId,
                    WmsDeclarationDocumentsBase::getDocumentCode, WmsDeclarationDocumentsBase::getCreateBy, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS);
            pushList.addAll(messageDelPush);
        }
    }

    /**
     * 内销订单变更审核驳回处理逻辑
     *
     * @param formId 变更单ID
     * @return 业务流转事件结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectedDomesticOrderChange(Long formId) {
        return saleChangeApprovalService.reject(formId);
    }

    /**
     * 内销订单变更审核通过处理逻辑
     *
     * @param formId 变更单ID
     * @return 业务流转事件结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedDomesticOrderChange(Long formId) {
        return saleChangeApprovalService.approve(formId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
    }

    /**
     * 计算出口订单变更差异（基于保存数据对比）
     *
     * @param sourceOrderId 出口订单ID
     * @param exportOrderVo 变更后的订单数据
     * @return 变更差异
     */
    private BizSaleChangeReqVo calculateExportDiff(Long sourceOrderId, BizExportOrderUpsertVo exportOrderVo) {
        BizExportOrderBase oldBase = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        List<BizExportOrderProduct> oldProducts = exportOrderProductService.getProductDetailListByOrderId(sourceOrderId);
        List<BizCost> oldCosts = bizCostService.getCostListByBillId(sourceOrderId);

        BizExportOrderBase newBase = BeanUtil.copyProperties(oldBase, BizExportOrderBase.class);
        if (exportOrderVo != null && exportOrderVo.getBase() != null) {
            BeanUtils.copyProperties(exportOrderVo.getBase(), newBase);
        }
        List<BizExportOrderProduct> newProducts = exportOrderVo == null || exportOrderVo.getProducts() == null
                ? new ArrayList<>()
                : exportOrderVo.getProducts();
        List<BizCost> newCosts = exportOrderVo == null || exportOrderVo.getCost() == null
                ? new ArrayList<>()
                : buildEditedCosts(oldCosts, exportOrderVo.getCost());

        return buildExportDiffResult(sourceOrderId, oldBase, newBase, oldProducts, newProducts, oldCosts, newCosts);
    }

    /**
     * 计算内销订单变更差异（基于保存数据对比）
     *
     * @param sourceOrderId   内销订单ID
     * @param domesticOrderVo 变更后的订单数据
     * @return 变更差异
     */
    private BizSaleChangeReqVo calculateDomesticDiff(Long sourceOrderId, BizDomesticOrderAddReqVo domesticOrderVo, BizDomesticOrderBase oldBase) {
        List<BizDomesticOrderProduct> oldProducts = domesticOrderProductService.getProductDetailListByOrderId(sourceOrderId);
        List<BizCost> oldCosts = bizCostService.getCostListByBillId(sourceOrderId);

        BizDomesticOrderBase newBase = BeanUtil.copyProperties(oldBase, BizDomesticOrderBase.class);
        BeanUtils.copyProperties(domesticOrderVo.getOrderBase(), newBase);
        List<BizDomesticOrderProduct> newProducts = CollUtil.isEmpty(domesticOrderVo.getOrderProducts()) ? new ArrayList<>()
                : BeanUtil.copyToList(domesticOrderVo.getOrderProducts(), BizDomesticOrderProduct.class);
        List<BizCost> newCosts = domesticOrderVo.getOrderCosts() == null
                ? new ArrayList<>()
                : buildEditedCosts(oldCosts, domesticOrderVo.getOrderCosts());

        return buildDomesticDiffResult(sourceOrderId, oldBase, newBase, oldProducts, newProducts, oldCosts, newCosts);
    }

    /**
     * 计算内销订单变更差异（基于版本对比）
     *
     * @param id            变更单ID
     * @param sourceOrderId 内销订单ID
     * @return 变更差异
     */
    private BizSaleChangeReqVo calculateDomesticDiffFromVersion(Long id, Long sourceOrderId) {
        BizDomesticOrderBase oldBase = domesticOrderBaseService.checkAndGetOrder(sourceOrderId);
        List<BizDomesticOrderProduct> oldProducts = domesticOrderProductService.getProductDetailListByOrderId(sourceOrderId);
        List<BizCost> oldCosts = bizCostService.getCostListByBillId(sourceOrderId);

        BizDomesticOrderDetailVo versionDetail = domesticOrderBaseVersionService.getDomesticDetailByVersionId(id);
        BizDomesticOrderBase newBase = BeanUtil.copyProperties(versionDetail.getOrderBase(), BizDomesticOrderBase.class);
        List<BizDomesticOrderProduct> newProducts = mergeDomesticVersionProducts(
                id, oldProducts,
                versionDetail.getOrderProducts());
        List<BizCost> newCosts = CollUtil.isEmpty(versionDetail.getOrderCosts())
                ? new ArrayList<>()
                : versionDetail.getOrderCosts();

        return buildDomesticDiffResult(sourceOrderId, oldBase, newBase, oldProducts, newProducts, oldCosts, newCosts);
    }

    /**
     * 计算出口订单变更差异（基于版本对比）
     *
     * @param id            变更单ID
     * @param sourceOrderId 出口订单ID
     * @return 变更差异
     */
    private BizSaleChangeReqVo calculateExportDiffFromVersion(Long id, Long sourceOrderId) {
        BizExportOrderBase oldBase = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        List<BizExportOrderProduct> oldProducts = exportOrderProductService.getProductDetailListByOrderId(sourceOrderId);
        List<BizCost> oldCosts = bizCostService.getCostListByBillId(sourceOrderId);

        BizExportOrderDetailVo versionDetail = exportOrderBaseVersionService.getExportDetailByVersionId(id);
        BizExportOrderBase newBase = BeanUtil.copyProperties(versionDetail.getBase(), BizExportOrderBase.class);
        List<BizExportOrderProduct> newProducts = mergeExportVersionProducts(
                id, oldProducts,
                versionDetail.getProducts());
        List<BizCost> newCosts = CollUtil.isEmpty(versionDetail.getCosts())
                ? new ArrayList<>()
                : versionDetail.getCosts();

        return buildExportDiffResult(sourceOrderId, oldBase, newBase, oldProducts, newProducts, oldCosts, newCosts);
    }

    private List<BizDomesticOrderProduct> mergeDomesticVersionProducts(
            Long versionId, List<BizDomesticOrderProduct> oldProducts,
            List<BizDomesticOrderProductDetailRespVo> versionProducts) {
        if (CollUtil.isEmpty(versionProducts)) {
            return new ArrayList<>();
        }
        Map<Long, BizDomesticOrderProduct> oldProductMap = oldProducts.stream().collect(Collectors.toMap(BizDomesticOrderProduct::getId, Function.identity()));
        Map<Long, Long> originalIds = domesticProductVersions.list(new LambdaQueryWrapper<BizDomesticOrderProductVersion>()
                .eq(BizDomesticOrderProductVersion::getVersionId, versionId)).stream()
                .collect(Collectors.toMap(BizDomesticOrderProductVersion::getId, BizDomesticOrderProductVersion::getDomesticPdId));
        List<BizDomesticOrderProduct> mergedProducts = new ArrayList<>(versionProducts.size());
        for (BizDomesticOrderProductDetailRespVo versionProduct : versionProducts) {
            BizDomesticOrderProduct merged = new BizDomesticOrderProduct();
            BizDomesticOrderProduct oldProduct = oldProductMap.get(originalIds.get(versionProduct.getId()));
            if (oldProduct != null) {
                BeanUtils.copyProperties(oldProduct, merged);
            }
            BeanUtils.copyProperties(versionProduct, merged);
            Long originalId = originalIds.get(versionProduct.getId());
            if (!JHLongUtil.isNotNullOrZero(originalId) || (oldProduct != null
                    && (!Objects.equals(oldProduct.getSpuSnapshotId(), merged.getSpuSnapshotId())
                    || !Objects.equals(oldProduct.getPdId(), merged.getPdId())))) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, versionProduct.getId(), "版本原销售行身份不一致");
            }
            merged.setId(originalId);
            mergedProducts.add(merged);
        }
        return mergedProducts;
    }

    private List<BizExportOrderProduct> mergeExportVersionProducts(
            Long versionId, List<BizExportOrderProduct> oldProducts,
            List<BizExportOrderProductDetailRespVo> versionProducts) {
        if (CollUtil.isEmpty(versionProducts)) {
            return new ArrayList<>();
        }
        Map<Long, BizExportOrderProduct> oldProductMap = oldProducts.stream().collect(Collectors.toMap(BizExportOrderProduct::getId, Function.identity()));
        Map<Long, Long> originalIds = exportProductVersions.list(new LambdaQueryWrapper<BizExportOrderProductVersion>()
                .eq(BizExportOrderProductVersion::getVersionId, versionId)).stream()
                .collect(Collectors.toMap(BizExportOrderProductVersion::getId, BizExportOrderProductVersion::getExportPdId));
        List<BizExportOrderProduct> mergedProducts = new ArrayList<>(versionProducts.size());
        for (BizExportOrderProductDetailRespVo versionProduct : versionProducts) {
            BizExportOrderProduct merged = new BizExportOrderProduct();
            BizExportOrderProduct oldProduct = oldProductMap.get(originalIds.get(versionProduct.getId()));
            if (oldProduct != null) {
                BeanUtils.copyProperties(oldProduct, merged);
            }
            BeanUtils.copyProperties(versionProduct, merged);
            Long originalId = originalIds.get(versionProduct.getId());
            if (!JHLongUtil.isNotNullOrZero(originalId) || (oldProduct != null
                    && (!Objects.equals(oldProduct.getSpuSnapshotId(), merged.getSpuSnapshotId())
                    || !Objects.equals(oldProduct.getPdId(), merged.getPdId())))) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, versionProduct.getId(), "版本原销售行身份不一致");
            }
            merged.setId(originalId);
            mergedProducts.add(merged);
        }
        return mergedProducts;
    }

    private BizSaleChangeReqVo buildExportDiffResult(Long sourceOrderId,
                                                     BizExportOrderBase oldBase,
                                                     BizExportOrderBase newBase,
                                                     List<BizExportOrderProduct> oldProducts,
                                                     List<BizExportOrderProduct> newProducts,
                                                     List<BizCost> oldCosts,
                                                     List<BizCost> newCosts) {
        Set<BizChangeTypeEnum> changeTypes = new LinkedHashSet<>();
        List<BizExportOrderProduct> safeOldProducts = CollUtil.isEmpty(oldProducts) ? new ArrayList<>() : oldProducts;
        List<BizExportOrderProduct> safeNewProducts = CollUtil.isEmpty(newProducts) ? new ArrayList<>() : newProducts;

        if (oldBase != null && newBase != null && !Objects.equals(oldBase.getCurrencyId(), newBase.getCurrencyId())) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_CURRENCY);
        }


        //比较费用信息（List类型）
        if (!BeanJaversCompareUtil.compareList(oldCosts, newCosts, BizCost::new, IGNORED_DIFF_FIELDS.getOrDefault("bizCosts", Set.of())).isEmpty()) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_FEE);
        }

        List<BizExportOrderProduct> addedProducts = new ArrayList<>();
        List<BizExportOrderProduct> deletedProducts = new ArrayList<>();
        Map<Long, BizExportOrderProduct> oldMap = safeOldProducts.stream()
                .filter(p -> p.getSpuSnapshotId() != null)
                .collect(Collectors.toMap(BizExportOrderProduct::getSpuSnapshotId, Function.identity(), (a, b) -> a));

        // 1. 新增产品：spuSnapshotId 为空的新产品一定是新增的
        for (BizExportOrderProduct product : safeNewProducts) {
            if (product.getSpuSnapshotId() == null) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(product);
            }
        }

        Map<Long, BizExportOrderProduct> newMap = safeNewProducts.stream()
                .filter(p -> p.getSpuSnapshotId() != null)
                .collect(Collectors.toMap(BizExportOrderProduct::getSpuSnapshotId, Function.identity(), (a, b) -> a));

        // 2. 新增产品：spuSnapshotId 不为空但旧表中没有的
        for (Map.Entry<Long, BizExportOrderProduct> entry : newMap.entrySet()) {
            if (!oldMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(entry.getValue());
            }
        }
        // 3. 删除产品 = 旧有新无
        for (Map.Entry<Long, BizExportOrderProduct> entry : oldMap.entrySet()) {
            if (!newMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.DEL_PD);
                deletedProducts.add(entry.getValue());
            }
        }
        // 4. 共有产品 -> 逐字段对比
        for (Map.Entry<Long, BizExportOrderProduct> entry : oldMap.entrySet()) {
            BizExportOrderProduct newProduct = newMap.get(entry.getKey());
            if (newProduct != null) {
                compareExportProductFields(entry.getValue(), newProduct, changeTypes);
            }
        }

        BizSaleChangeReqVo.ExportChangeReqVo exportChangeReqVo = new BizSaleChangeReqVo.ExportChangeReqVo();
        exportChangeReqVo.setExportOrderBase(newBase);
        exportChangeReqVo.setProducts(safeNewProducts);
        exportChangeReqVo.setAddedProducts(addedProducts);
        exportChangeReqVo.setDeletedProducts(deletedProducts);

        BizSaleChangeReqVo reqVo = new BizSaleChangeReqVo();
        reqVo.setSaleOrderId(sourceOrderId);
        reqVo.setSaleOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        reqVo.setChangeTypes(changeTypes.stream().map(BizChangeTypeEnum::getType).collect(Collectors.toList()));
        reqVo.setExportChangeReqVo(exportChangeReqVo);
        return reqVo;
    }

    private BizSaleChangeReqVo buildDomesticDiffResult(Long sourceOrderId,
                                                       BizDomesticOrderBase oldBase,
                                                       BizDomesticOrderBase newBase,
                                                       List<BizDomesticOrderProduct> oldProducts,
                                                       List<BizDomesticOrderProduct> newProducts,
                                                       List<BizCost> oldCosts,
                                                       List<BizCost> newCosts) {
        Set<BizChangeTypeEnum> changeTypes = new LinkedHashSet<>();
        List<BizDomesticOrderProduct> safeOldProducts = CollUtil.isEmpty(oldProducts) ? new ArrayList<>() : oldProducts;
        List<BizDomesticOrderProduct> safeNewProducts = CollUtil.isEmpty(newProducts) ? new ArrayList<>() : newProducts;

        if (oldBase != null && newBase != null && !Objects.equals(oldBase.getCurrencyTypeId(), newBase.getCurrencyTypeId())) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_CURRENCY);
        }
        if (!BeanJaversCompareUtil.compareList(oldCosts, newCosts, BizCost::new, IGNORED_DIFF_FIELDS.getOrDefault("bizCosts", Set.of())).isEmpty()) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_FEE);
        }

        List<BizDomesticOrderProduct> addedProducts = new ArrayList<>();
        List<BizDomesticOrderProduct> deletedProducts = new ArrayList<>();
        Map<Long, BizDomesticOrderProduct> oldMap = safeOldProducts.stream()
                .filter(p -> p.getSpuSnapshotId() != null)
                .collect(Collectors.toMap(BizDomesticOrderProduct::getSpuSnapshotId, Function.identity(), (a, b) -> a));

        // 1. 新增产品：spuSnapshotId 为空的新产品一定是新增的
        for (BizDomesticOrderProduct product : safeNewProducts) {
            if (product.getSpuSnapshotId() == null) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(product);
            }
        }

        Map<Long, BizDomesticOrderProduct> newMap = safeNewProducts.stream()
                .filter(p -> p.getSpuSnapshotId() != null)
                .collect(Collectors.toMap(BizDomesticOrderProduct::getSpuSnapshotId, Function.identity(), (a, b) -> a));

        // 2. 新增产品：spuSnapshotId 不为空但旧表中没有的
        for (Map.Entry<Long, BizDomesticOrderProduct> entry : newMap.entrySet()) {
            if (!oldMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(entry.getValue());
            }
        }
        // 3. 删除产品 = 旧有新无
        for (Map.Entry<Long, BizDomesticOrderProduct> entry : oldMap.entrySet()) {
            if (!newMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.DEL_PD);
                deletedProducts.add(entry.getValue());
            }
        }
        // 4. 共有产品 -> 逐字段对比
        for (Map.Entry<Long, BizDomesticOrderProduct> entry : oldMap.entrySet()) {
            BizDomesticOrderProduct newProduct = newMap.get(entry.getKey());
            if (newProduct != null) {
                compareDomesticProductFields(entry.getValue(), newProduct, changeTypes);
            }
        }

        BizSaleChangeReqVo.DomesticChangeReqVo domesticChangeReqVo = new BizSaleChangeReqVo.DomesticChangeReqVo();
        domesticChangeReqVo.setDomesticOrderBase(newBase);
        domesticChangeReqVo.setProducts(safeNewProducts);
        domesticChangeReqVo.setAddedProducts(addedProducts);
        domesticChangeReqVo.setDeletedProducts(deletedProducts);

        BizSaleChangeReqVo reqVo = new BizSaleChangeReqVo();
        reqVo.setSaleOrderId(sourceOrderId);
        reqVo.setSaleOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        reqVo.setChangeTypes(changeTypes.stream().map(BizChangeTypeEnum::getType).collect(Collectors.toList()));
        reqVo.setDomesticChangeReqVo(domesticChangeReqVo);
        return reqVo;
    }

    private void compareExportProductFields(BizExportOrderProduct oldProduct,
                                            BizExportOrderProduct newProduct,
                                            Set<BizChangeTypeEnum> changeTypes) {
        // 比对标品数量 + 赠品数量
        compareQuantityChange(AmountUtil.addSevenPlaces(oldProduct.getQuantity(), oldProduct.getGiveawayCount()),
                AmountUtil.addSevenPlaces(newProduct.getQuantity(), newProduct.getGiveawayCount()), changeTypes);
        // 比对单价和包装ID
        comparePriceAndPackage(oldProduct.getUnitPrice(), newProduct.getUnitPrice(),
                oldProduct.getPackageSnapshotId(), newProduct.getPackageSnapshotId(), changeTypes);
    }

    private void compareDomesticProductFields(BizDomesticOrderProduct oldProduct,
                                              BizDomesticOrderProduct newProduct,
                                              Set<BizChangeTypeEnum> changeTypes) {
        // 比对标品数量 + 赠品数量
        compareQuantityChange(AmountUtil.addSevenPlaces(oldProduct.getCount(), oldProduct.getGiveawayCount()),
                AmountUtil.addSevenPlaces(newProduct.getCount(), newProduct.getGiveawayCount()), changeTypes);
        comparePriceAndPackage(oldProduct.getUnitPrice(), newProduct.getUnitPrice(),
                oldProduct.getPackageSnapshotId(), newProduct.getPackageSnapshotId(), changeTypes);
    }

    private void compareQuantityChange(BigDecimal oldValue, BigDecimal newValue, Set<BizChangeTypeEnum> changeTypes) {
        int compare = safeDecimal(newValue).compareTo(safeDecimal(oldValue));
        if (compare > 0) {
            // 如果标品数量大于原有数量时 要判断原有标品是否为0 当从赠品改为标品时存在该场景 原有：标品0 赠品5 把赠品改成标品
            if (safeDecimal(oldValue).compareTo(BigDecimal.ZERO) > 0) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD_NUM);
            }
        } else if (compare < 0) {
            changeTypes.add(BizChangeTypeEnum.DEC_PD_NUM);
        }
    }

    private void compareGiveawayChange(BigDecimal oldValue, BigDecimal newValue, Set<BizChangeTypeEnum> changeTypes) {
        int compare = safeDecimal(newValue).compareTo(safeDecimal(oldValue));
        if (compare > 0) {
            changeTypes.add(BizChangeTypeEnum.ADD_GIVE_PD);
        } else if (compare < 0) {
            changeTypes.add(BizChangeTypeEnum.DEL_GIVE_PD);
        }
    }

    private void comparePriceAndPackage(BigDecimal oldPrice, BigDecimal newPrice,
                                        Long oldPackageId, Long newPackageId,
                                        Set<BizChangeTypeEnum> changeTypes) {
        if (safeDecimal(oldPrice).compareTo(safeDecimal(newPrice)) != 0) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_PD_PRICE);
        }
        if (!Objects.equals(oldPackageId, newPackageId)) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_PD_PACKAGE);
        }
    }

    private BigDecimal safeDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private List<BizCost> buildEditedCosts(List<BizCost> oldCosts, com.huake.erp.business.vo.req.BizCostManageVo costManageVo) {
        List<BizCost> editedCosts = CollUtil.isEmpty(oldCosts)
                ? new ArrayList<>()
                : oldCosts.stream().map(cost -> BeanUtil.copyProperties(cost, BizCost.class)).collect(Collectors.toList());
        if (costManageVo == null) {
            return editedCosts;
        }

        Map<Long, BizCost> costMap = editedCosts.stream()
                .filter(cost -> cost.getId() != null)
                .collect(Collectors.toMap(BizCost::getId, Function.identity(), (a, b) -> a, HashMap::new));

        if (CollUtil.isNotEmpty(costManageVo.getDeleteCostIds())) {
            costManageVo.getDeleteCostIds().forEach(costMap::remove);
        }
        if (CollUtil.isNotEmpty(costManageVo.getEditCosts())) {
            for (BizCost editCost : costManageVo.getEditCosts()) {
                if (editCost.getId() == null) {
                    editedCosts.add(BeanUtil.copyProperties(editCost, BizCost.class));
                    continue;
                }
                BizCost target = costMap.get(editCost.getId());
                if (target == null) {
                    BizCost copied = BeanUtil.copyProperties(editCost, BizCost.class);
                    editedCosts.add(copied);
                    costMap.put(copied.getId(), copied);
                } else {
                    BeanUtils.copyProperties(editCost, target);
                }
            }
        }
        if (CollUtil.isNotEmpty(costManageVo.getAddCosts())) {
            editedCosts.addAll(costManageVo.getAddCosts().stream()
                    .map(cost -> BeanUtil.copyProperties(cost, BizCost.class))
                    .collect(Collectors.toList()));
        }

        return editedCosts.stream()
                .filter(cost -> cost.getId() == null || !CollUtil.contains(costManageVo.getDeleteCostIds(), cost.getId()))
                .collect(Collectors.toList());
    }

    private void updateChangeOrderOnApproval(Long formId, BizSaleOrderChange changeOrder) {
        // 异步完成时保留审批框架已保存的免审状态；同步回调的审批状态仍由框架在回调返回后更新。
        Integer targetFlowState = Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                ? PcsFlowStateEnum.EMPTY.getCode() : PcsFlowStateEnum.AGREED.getCode();
        LambdaUpdateWrapper<BizSaleOrderChange> updateWrapper = new LambdaUpdateWrapper<BizSaleOrderChange>()
                .set(BizSaleOrderChange::getFlowState, targetFlowState)
                .set(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizSaleOrderChange::getUpdateTime, new Date())
                .eq(BizSaleOrderChange::getId, formId);
        update(updateWrapper);
        if (Integer.valueOf(2).equals(changeOrder.getVersion())) {
            LambdaUpdateWrapper<BizSaleOrderChange> v1UpdateWrapper = new LambdaUpdateWrapper<BizSaleOrderChange>()
                    .set(BizSaleOrderChange::getFlowState, targetFlowState)
                    .set(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                    .set(BizSaleOrderChange::getUpdateTime, new Date())
                    .eq(BizSaleOrderChange::getSourceOrderId, changeOrder.getSourceOrderId())
                    .eq(BizSaleOrderChange::getSourceOrderType, changeOrder.getSourceOrderType())
                    .eq(BizSaleOrderChange::getIsInitVersion, true);
            update(v1UpdateWrapper);
        }
    }

    /**
     * 同一完成事务内，按变更单、通知目标单据集合及消息类型去重；重复执行时，由单据原状态检查和本地步骤事务防止重复保存消息。
     */
    private List<MessagePushParamVo> deduplicateMessages(Long changeId, List<MessagePushParamVo> messages) {
        Set<String> seen = new HashSet<>();
        return messages.stream().filter(message -> {
            var param = message.getPushParam();
            String targets = param.getMessageJumpParamVos() == null ? "" : param.getMessageJumpParamVos().stream()
                    .map(target -> target.getBillType() + ":" + target.getBillId()).distinct().sorted().collect(Collectors.joining(","));
            String users = param.getToIds().stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining(","));
            String key = changeId + ":" + message.getMessageKeyEnum() + ":" + targets + ":" + users;
            // 删除通知跳转到销售订单，消息正文保留被删除单据的编码，便于区分多批删除。
            return seen.add(key + ":" + JSONObject.toJSONString(param.getBodyParam()));
        }).toList();
    }

    /**
     * 推送变更审核通过消息通知 (根据 sourceOrderType 动态适配单据类型)
     */
    private void pushChangeApproveMsg(List<MessagePushParamVo> pushList) {
        if (CollUtil.isNotEmpty(pushList)) {
            for (MessagePushParamVo messagePushParamVo : pushList) {
                MessagePushUtil.syncPushMessage(messagePushParamVo.getMessageKeyEnum(), messagePushParamVo.getPushParam());
            }
        }
    }

    /**
     * 推送变更审核驳回消息通知 (根据 sourceOrderType 动态适配单据类型)
     */
    private void pushChangeRejectMsg(BizSaleOrderChange changeOrder) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String rejectName = user.getOriginalUser().getRealName();
        List<Long> userIds = Lists.newArrayList(changeOrder.getPreparedBy());
        String comment = processService.getCurrentComment(changeOrder.getId(), user.getUserId(), PcsApproveResultEnum.REJECTED);
        Locale locale = UserLocaleContextHolder.getLocale();
        Integer billTypeValue = changeOrder.getSourceOrderType();
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(billTypeValue);
        MessageBodyParam bodyParam = new MessageBodyParam();
        bodyParam.setContentParams(new Object[]{i18nConverter.convertConstant(billTypeValue, locale), changeOrder.getSourceOrderCode(), rejectName, comment});
        MessagePushParam pushParam = new MessagePushParam(userIds);
        pushParam.setBodyParam(bodyParam);
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(
                changeOrder.getSourceOrderId(), billTypeEnum, changeOrder.getSourceOrderCode(), changeOrder.getSourcePreparedBy()));
        MessagePushUtil.syncPushMessage(MessageKeyEnum.ORDER_CHANGE_REJECT_MSG, pushParam);
    }

    /**
     * 出口订单变更前置黑名单校验
     *
     * @param exportOrderId 出口订单Id
     * @return 校验结果
     */
    public BaseResult<Object> beforeExportBlackListValidation(Long exportOrderId) {
        // 1. 判断是否存在已生成且未完成的变更单 (一个订单同时只能存在一个进行中的变更单)
        Integer sourceOrderType = BizSourceBillTypeEnum.EXPORT_ORDER.getValue();
        Long changeOrderCount = getUnCompletedChangeOrderCount(exportOrderId, sourceOrderType);
        if (changeOrderCount > 0) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39537);
        }
        return exportOrderBaseChangeService.beforeBlackListValidation(exportOrderId);
    }

    /**
     * 获取出口订单未完成变更单数量
     *
     * @param exportOrderId   出口订单Id
     * @param sourceOrderType 订单类型
     * @return 未完成变更单数量
     */
    public Long getUnCompletedChangeOrderCount(Long exportOrderId, Integer sourceOrderType) {
        LambdaQueryWrapper<BizSaleOrderChange> queryWrapper = new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getSourceOrderId, exportOrderId)
                .eq(BizSaleOrderChange::getSourceOrderType, sourceOrderType)
                .eq(BizSaleOrderChange::getIsInitVersion, false)
                .ne(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue());
        return baseMapper.selectCount(queryWrapper);
    }

    /**
     * 出口订单变更后置黑名单校验
     *
     * @param exportOrderId 出口订单Id
     * @param isSubmit      是否提交
     * @param diffResult    差异结果
     * @return 校验结果
     */
    public BaseResult<Object> afterExportBlackListValidation(Long exportOrderId, Boolean isSubmit, BizSaleChangeReqVo diffResult, BizExportOrderChangeEditVo editVo) {
        saleChangeQuantityService.prepare(diffResult);

        BaseResult<Object> blackListValidation;
        if (!isSubmit) {
            blackListValidation = beforeExportBlackListValidation(exportOrderId);
            if (blackListValidation != null && !blackListValidation.isSuccess()) {
                return blackListValidation;
            }
        }
        // 2、校验内销订单及下游是否满足变更条件
        blackListValidation = exportOrderBaseChangeService.afterBlackListValidation(exportOrderId, diffResult, editVo);
        if (blackListValidation != null && !blackListValidation.isSuccess()) {
            return blackListValidation;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 内销订单变更前置黑名单校验
     *
     * @param domesticOrderId 内销订单Id
     * @return 校验结果
     */
    public BaseResult<Object> beforeDomesticBlackListValidation(Long domesticOrderId) {
        // 1. 判断该数据是否存在变更中且未结束流程版本数据
        Integer sourceOrderType = BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue();
        Long changeOrderCount = getUnCompletedChangeOrderCount(domesticOrderId, sourceOrderType);
        if (changeOrderCount > 0) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39537); // 单据存在正在审批中的变更单
        }
        return domesticOrderBaseChangeService.beforeBlackListValidation(domesticOrderId);
    }

    /**
     * 内销订单变更后置黑名单校验
     *
     * @param domesticOrderId 内销订单Id
     * @param isSubmit        是否提交
     * @param diffResult      差异结果
     * @return 校验结果
     */
    public BaseResult<Object> afterDomesticBlackListValidation(Long domesticOrderId, Boolean isSubmit, BizSaleChangeReqVo diffResult, BizDomesticOrderChangeEditVo editVo) {
        saleChangeQuantityService.prepare(diffResult);

        BaseResult<Object> blackListValidation;
        if (!isSubmit) {
            blackListValidation = beforeDomesticBlackListValidation(domesticOrderId);
            if (!blackListValidation.isSuccess()) {
                return blackListValidation;
            }
        }
        // 2、校验内销订单及下游是否满足变更条件
        blackListValidation = domesticOrderBaseChangeService.afterBlackListValidation(domesticOrderId, diffResult, editVo);
        if (blackListValidation != null && !blackListValidation.isSuccess()) {
            return blackListValidation;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取最大版本号的销售变更单
     */
    private BizSaleOrderChange getMaxVersionChangeOrder(Long orderId) {
        return getOne(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                .orderByDesc(BizSaleOrderChange::getVersion)
                .last("limit 1"));
    }

    /**
     * 撤回销售变更单（内销/出口通用）
     *
     * @param orderId 原订单ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revokeSubmit(Long orderId) {
        BizSaleOrderChange maxVersionChangeOrder = getMaxVersionChangeOrder(orderId);
        if (maxVersionChangeOrder == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39560);
        }
        getSelf().delete(maxVersionChangeOrder.getId(), 2);
        return BaseResult.ofSuccess();
    }

    /**
     * 销售变更单-取消提交（内销/出口通用）
     *
     * @param id 变更单ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizSaleOrderChange.class, currentPeopleFields = {}, ids = "#id")
    public BaseResult<Object> cancelSubmit(Long id) {
        // 使用该方法获取存在性校验，不局限于出口，后续内部可能改名
        BizSaleOrderChange changeOrder = lockExistingChange(id);
        if (!Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                || !Objects.equals(changeOrder.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        BaseResult<Object> cancel = processOperation.cancel(id);
        if (!cancel.isSuccess()) {
            return cancel;
        }

        LambdaUpdateWrapper<BizSaleOrderChange> updateWrapper = new LambdaUpdateWrapper<BizSaleOrderChange>()
                .set(BizSaleOrderChange::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizSaleOrderChange::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(BizSaleOrderChange::getSubmitTime, null)
                .set(BizSaleOrderChange::getUpdateTime, new Date())
                .eq(BizSaleOrderChange::getId, id)
                .eq(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizSaleOrderChange::getFlowState, PcsFlowStateEnum.PENDING.getCode());
        if (!update(updateWrapper)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 销售变更单-批量删除
     *
     * @param idList 变更单ID列表
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SALE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.DELETE, ids = "#idList")
    public BaseResult<BizSaleOrderChange> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        for (Long id : idList) {
            getSelf().delete(id, 1);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 销售变更单-删除单条
     *
     * @param id 变更单ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizSaleOrderChange.class, currentPeopleFields = {}, ids = "#id")
    public BaseResult<BizSaleOrderChange> delete(Long id, Integer deleteType) {
        BizSaleOrderChange changeOrder = lockExistingChange(id);
        // deleteType 1:删除 2:撤回变更
        if (deleteType == 1) {
            // 只允许删除未完成的变更单
            if (!Objects.equals(changeOrder.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_STATUS_NOT_UNFINISHED_CANNOT_BE_DELETED, changeOrder.getChangeCode());
            }
            // 审核中或已通过的不能删除
            if (Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                    || Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_STATUS_NOT_UNSUBMIT_AND_REJECTED_CANNOT_BE_DELETED);
            }
        } else {
            // 只允许删除未完成的变更单
            if (!Objects.equals(changeOrder.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.E39547);
            }
            // 审核中或已通过的不能删除
            if (Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                    || Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
                throw new ServiceException(BusinessCenterErrorCode.E39547);
            }
        }


        // 区分出口和内销
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(changeOrder.getSourceOrderType())) {
            // 解冻订单及下游 (销售变更单对应的服务提供解冻方法)
            unfreezeDomesticDownstream(changeOrder.getSourceOrderId(), changeOrder.getSourceOrderStatus());
            // 删除内销变更单关联的版本数据
            domesticOrderBaseVersionService.deleteVersionData(changeOrder.getId());
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(changeOrder.getSourceOrderType())) {
            // 解冻订单及下游 (销售变更单对应的服务提供解冻方法)
            unfreezeExportDownstream(changeOrder.getSourceOrderId(), changeOrder.getSourceOrderStatus());
            // 删除出口变更单关联的版本数据
            exportOrderBaseVersionService.deleteVersionData(changeOrder.getId());
        }

        // 如果是首次变更（version=2），一并删除 V1 快照记录和版本数据
        if (Objects.equals(changeOrder.getVersion(), 2)) {
            BizSaleOrderChange v1 = getOne(new LambdaQueryWrapper<BizSaleOrderChange>()
                    .eq(BizSaleOrderChange::getSourceOrderId, changeOrder.getSourceOrderId())
                    .eq(BizSaleOrderChange::getSourceOrderType, changeOrder.getSourceOrderType())
                    .eq(BizSaleOrderChange::getIsInitVersion, true));
            if (v1 != null) {
                if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(changeOrder.getSourceOrderType())) {
                    domesticOrderBaseVersionService.deleteVersionData(v1.getId());
                } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(changeOrder.getSourceOrderType())) {
                    exportOrderBaseVersionService.deleteVersionData(v1.getId());
                }
                baseMapper.physicalDeleteById(v1.getId());
            }
        }
        // 物理删除变更单
        baseMapper.physicalDeleteById(id);
        // 删除变更单相关消息
        MessagePushUtil.deleteMessageByBillIdsAndBillType(Lists.newArrayList(id), BizSourceBillTypeEnum.SALE_CHANGE_ORDER.getValue());
        return BaseResult.ofSuccess();
    }

    // ==================== 版本对比功能 ====================

    /**
     * 对比时忽略的字段（按模块）
     */
    private static final Map<String, Set<String>> IGNORED_DIFF_FIELDS = Map.of(
            "base", Set.of("id", "createTime", "updateTime", "createBy", "updateBy",
                    "orgId", "tenantId", "deleted", "version"),
            "orderTrade", Set.of("id", "createTime", "updateTime", "createBy", "updateBy",
                    "orgId", "tenantId", "deleted", "exportOdId", "domesticOrderId"),
            "orderFinance", Set.of("id", "createTime", "updateTime", "createBy", "updateBy",
                    "orgId", "tenantId", "deleted", "exportOdId", "domesticOrderId"),
            "costs", Set.of("id", "createTime", "updateTime", "createBy", "updateBy",
                    "orgId", "tenantId", "deleted", "orderId", "sourceBillType"),
            "collectionPlans", Set.of("id", "createTime", "updateTime", "createBy", "updateBy",
                    "orgId", "tenantId", "deleted", "exportOdId", "domesticOrderId"),
            "definition", Set.of("id", "createTime", "updateTime", "createBy", "updateBy",
                    "orgId", "tenantId", "deleted", "orderId")
    );

    /**
     * 出口订单变更单版本对比详情
     */
    public BaseResult<BizExportOrderVersionCompareRespVo> getVersionCompareDetailExport(
            BizSaleOrderVersionCompareReqVo reqVo) {
        Long versionBase = reqVo.getVersionBase();
        Long versionTarget = reqVo.getVersionTarget();

        SecurityUserInfo user = SecurityUtil.getUser();

        CompletableFuture<BizExportOrderDetailVo> baseFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return exportOrderBaseVersionService.getExportDetailByVersionId(versionBase);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<BizExportOrderDetailVo> targetFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return exportOrderBaseVersionService.getExportDetailByVersionId(versionTarget);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture.allOf(baseFuture, targetFuture).join();

        BizExportOrderDetailVo baseVersion;
        BizExportOrderDetailVo targetVersion;
        try {
            baseVersion = baseFuture.get();
            targetVersion = targetFuture.get();
        } catch (Exception e) {
            log.error("出口订单版本对比查询异常", e);
            throw new ServiceException(BusinessCenterErrorCode.E39542);
        }

        Map<String, Object> diffFields = buildExportDiffFields(baseVersion, targetVersion);

        BizExportOrderVersionCompareRespVo respVo = new BizExportOrderVersionCompareRespVo();
        respVo.setBaseVersion(baseVersion);
        respVo.setTargetVersion(targetVersion);
        respVo.setDiffFields(diffFields);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 内销订单变更单版本对比详情
     */
    public BaseResult<BizDomesticOrderVersionCompareRespVo> getVersionCompareDetailDomestic(
            BizSaleOrderVersionCompareReqVo reqVo) {
        Long versionBase = reqVo.getVersionBase();
        Long versionTarget = reqVo.getVersionTarget();

        SecurityUserInfo user = SecurityUtil.getUser();

        CompletableFuture<BizDomesticOrderDetailVo> baseFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return domesticOrderBaseVersionService.getDomesticDetailByVersionId(versionBase);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<BizDomesticOrderDetailVo> targetFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return domesticOrderBaseVersionService.getDomesticDetailByVersionId(versionTarget);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture.allOf(baseFuture, targetFuture).join();

        BizDomesticOrderDetailVo baseVersion;
        BizDomesticOrderDetailVo targetVersion;
        try {
            baseVersion = baseFuture.get();
            targetVersion = targetFuture.get();
        } catch (Exception e) {
            log.error("内销订单版本对比查询异常", e);
            throw new ServiceException(BusinessCenterErrorCode.E39542);
        }

        Map<String, Object> diffFields = buildDomesticDiffFields(baseVersion, targetVersion);

        BizDomesticOrderVersionCompareRespVo respVo = new BizDomesticOrderVersionCompareRespVo();
        respVo.setBaseVersion(baseVersion);
        respVo.setTargetVersion(targetVersion);
        respVo.setDiffFields(diffFields);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 出口订单变更单版本对比产品列表
     */
    public BaseResult<BizExportProductVersionCompareRespVo> getVersionCompareProductsExport(
            BizSaleOrderVersionCompareReqVo reqVo) {
        Long versionBase = reqVo.getVersionBase();
        Long versionTarget = reqVo.getVersionTarget();

        SecurityUserInfo user = SecurityUtil.getUser();

        // 并发查询产品版本数据
        CompletableFuture<List<BizExportOrderProductDetailRespVo>> baseAllFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return exportOrderBaseVersionService.getVersionProductDetails(versionBase);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<List<BizExportOrderProductDetailRespVo>> targetAllFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return exportOrderBaseVersionService.getVersionProductDetails(versionTarget);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture.allOf(baseAllFuture, targetAllFuture).join();

        List<BizExportOrderProductDetailRespVo> baseAll;
        List<BizExportOrderProductDetailRespVo> targetAll;
        try {
            baseAll = baseAllFuture.get();
            targetAll = targetAllFuture.get();
        } catch (Exception e) {
            log.error("出口订单版本对比产品查询异常", e);
            throw new ServiceException(BusinessCenterErrorCode.E39542);
        }

        // 分页处理
        Page<BizExportOrderProductDetailRespVo> baseProducts = manualPage(baseAll, reqVo.getPageNumBase(), reqVo.getPageSizeBase());
        Page<BizExportOrderProductDetailRespVo> targetProducts = manualPage(targetAll, reqVo.getPageNumTarget(), reqVo.getPageSizeTarget());

        // 对比产品差异
        Map<Long, BizExportOrderProductDetailRespVo> targetPdMap = buildExportPdIdMap(targetAll);
        Map<Long, BizExportOrderProductDetailRespVo> basePdMap = buildExportPdIdMap(baseAll);
        Map<Long, Map<String, Boolean>> baseDiffFields = buildExportProductDiffFields(baseProducts.getRecords(), targetPdMap);
        Map<Long, Map<String, Boolean>> targetDiffFields = buildExportProductDiffFields(targetProducts.getRecords(), basePdMap);

        BizExportProductVersionCompareRespVo respVo = new BizExportProductVersionCompareRespVo();
        respVo.setBaseProducts(baseProducts);
        respVo.setTargetProducts(targetProducts);
        respVo.setBaseDiffFields(baseDiffFields);
        respVo.setTargetDiffFields(targetDiffFields);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 内销订单变更单版本对比产品列表
     */
    public BaseResult<BizDomesticProductVersionCompareRespVo> getVersionCompareProductsDomestic(
            BizSaleOrderVersionCompareReqVo reqVo) {
        Long versionBase = reqVo.getVersionBase();
        Long versionTarget = reqVo.getVersionTarget();

        SecurityUserInfo user = SecurityUtil.getUser();

        CompletableFuture<List<BizDomesticOrderProductDetailRespVo>> baseAllFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return domesticOrderBaseVersionService.getVersionProductDetails(versionBase, null);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<List<BizDomesticOrderProductDetailRespVo>> targetAllFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return domesticOrderBaseVersionService.getVersionProductDetails(versionTarget, null);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture.allOf(baseAllFuture, targetAllFuture).join();

        List<BizDomesticOrderProductDetailRespVo> baseAll;
        List<BizDomesticOrderProductDetailRespVo> targetAll;
        try {
            baseAll = baseAllFuture.get();
            targetAll = targetAllFuture.get();
        } catch (Exception e) {
            log.error("内销订单版本对比产品查询异常", e);
            throw new ServiceException(BusinessCenterErrorCode.E39542);
        }

        Page<BizDomesticOrderProductDetailRespVo> baseProducts = manualPage(baseAll, reqVo.getPageNumBase(), reqVo.getPageSizeBase());
        Page<BizDomesticOrderProductDetailRespVo> targetProducts = manualPage(targetAll, reqVo.getPageNumTarget(), reqVo.getPageSizeTarget());

        Map<Long, BizDomesticOrderProductDetailRespVo> targetPdMap = buildDomesticPdIdMap(targetAll);
        Map<Long, BizDomesticOrderProductDetailRespVo> basePdMap = buildDomesticPdIdMap(baseAll);
        Map<Long, Map<String, Boolean>> baseDiffFields = buildDomesticProductDiffFields(baseProducts.getRecords(), targetPdMap);
        Map<Long, Map<String, Boolean>> targetDiffFields = buildDomesticProductDiffFields(targetProducts.getRecords(), basePdMap);

        BizDomesticProductVersionCompareRespVo respVo = new BizDomesticProductVersionCompareRespVo();
        respVo.setBaseProducts(baseProducts);
        respVo.setTargetProducts(targetProducts);
        respVo.setBaseDiffFields(baseDiffFields);
        respVo.setTargetDiffFields(targetDiffFields);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询版本信息（出口/内销通用）
     */
    public BaseResult<BizSaleChangeVersionInfoVo> getVersionInfo(BizSaleChangeVersionInfoReqVo reqVo) {
        Long orderId = reqVo.getOrderId();
        Long changeId = reqVo.getChangeId();
        String reqVersionBase = reqVo.getVersionBase();
        String reqVersionTarget = reqVo.getVersionTarget();

        String versionBase = null;
        String versionTarget = null;
        List<BizSaleOrderChange> changes = new ArrayList<>();

        if (changeId != null) {
            BizSaleOrderChange currentChange = baseMapper.selectById(changeId);
            if (currentChange == null) {
                throw new ServiceException(BusinessCenterErrorCode.E39560);
            }
            orderId = currentChange.getSourceOrderId();

            changes = baseMapper.selectList(
                    new LambdaQueryWrapper<BizSaleOrderChange>()
                            .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                            .eq(BizSaleOrderChange::getSourceOrderType, currentChange.getSourceOrderType())
                            .orderByAsc(BizSaleOrderChange::getVersion));

            versionTarget = String.valueOf(currentChange.getVersion());
            for (int i = 0; i < changes.size(); i++) {
                if (changes.get(i).getId().equals(currentChange.getId())) {
                    if (i > 0) {
                        versionBase = String.valueOf(changes.get(i - 1).getVersion());
                    } else {
                        versionBase = String.valueOf(currentChange.getVersion());
                    }
                    break;
                }
            }
            if (versionBase == null) {
                versionBase = versionTarget;
            }
        } else if (orderId != null) {
            Integer sourceOrderType = reqVo.getSourceOrderType();
            changes = baseMapper.selectList(
                    new LambdaQueryWrapper<BizSaleOrderChange>()
                            .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                            .eq(sourceOrderType != null, BizSaleOrderChange::getSourceOrderType, sourceOrderType)
                            .eq(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                            .orderByAsc(BizSaleOrderChange::getVersion));

            versionTarget = reqVersionTarget;
            if (cn.hutool.core.text.CharSequenceUtil.isNotBlank(reqVersionBase)) {
                versionBase = reqVersionBase;
            } else {
                versionBase = versionTarget;
                for (int i = 0; i < changes.size(); i++) {
                    if (String.valueOf(changes.get(i).getVersion()).equals(versionTarget)) {
                        if (i > 0) {
                            versionBase = String.valueOf(changes.get(i - 1).getVersion());
                        }
                        break;
                    }
                }
            }
        }

        BizSaleChangeVersionInfoVo result = new BizSaleChangeVersionInfoVo();
        result.setVersionBase(versionBase);
        result.setVersionTarget(versionTarget);

        List<BizSaleChangeVersionItemInfoVo> items = new ArrayList<>();
        if (CollUtil.isNotEmpty(changes)) {
            for (BizSaleOrderChange v : changes) {
                BizSaleChangeVersionItemInfoVo item = new BizSaleChangeVersionItemInfoVo();
                item.setVersion("V" + v.getVersion());
                item.setChangeId(v.getId());

                String changeDateStr = "";
                if (v.getUpdateTime() != null) {
                    changeDateStr = DateUtil.format(v.getUpdateTime(), "yyyy-MM-dd");
                } else if (v.getCreateTime() != null) {
                    changeDateStr = DateUtil.format(v.getCreateTime(), "yyyy-MM-dd");
                }
                item.setChangeDate(changeDateStr);
                items.add(item);

                if (String.valueOf(v.getVersion()).equals(versionBase)) {
                    result.setBaseChangeDate(changeDateStr);
                }
                if (String.valueOf(v.getVersion()).equals(versionTarget)) {
                    result.setTargetChangeDate(changeDateStr);
                }
            }
        }
        result.setVersionItems(items);

        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询销售订单所有版本列表（用于页面下拉选择）
     *
     * @param orderId         销售订单Id（即变更单的 sourceOrderId）
     * @param sourceOrderType 订单类型
     * @return 版本号列表，按版本号升序排列
     */
    public BaseResult<List<Integer>> getVersionListByOrderId(Long orderId, Integer sourceOrderType) {
        List<BizSaleOrderChange> changes = baseMapper.selectList(
                new LambdaQueryWrapper<BizSaleOrderChange>()
                        .select(BizSaleOrderChange::getVersion)
                        .eq(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                        .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                        .eq(sourceOrderType != null, BizSaleOrderChange::getSourceOrderType, sourceOrderType)
                        .orderByAsc(BizSaleOrderChange::getVersion));

        List<Integer> versions = changes.stream()
                .map(BizSaleOrderChange::getVersion)
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(versions);
    }

    // ==================== 版本对比-私有辅助方法 ====================

    /**
     * 构建出口订单差异字段Map
     */
    private Map<String, Object> buildExportDiffFields(BizExportOrderDetailVo base, BizExportOrderDetailVo target) {
        Map<String, Object> diffFields = new LinkedHashMap<>();
        // 基础信息
        diffFields.put("base", BeanJaversCompareUtil.compareObject(base.getBase(), target.getBase(), IGNORED_DIFF_FIELDS.getOrDefault("base", Set.of())));
        // 费用信息
        diffFields.put("costs", BeanJaversCompareUtil.compareList(base.getCosts(), target.getCosts(), BizCost::new, IGNORED_DIFF_FIELDS.getOrDefault("costs", Set.of())));
        // 交易信息
        diffFields.put("trade", BeanJaversCompareUtil.compareObject(base.getTrade(), target.getTrade(), IGNORED_DIFF_FIELDS.getOrDefault("trade", Set.of())));
        // 财务信息
        diffFields.put("finance", BeanJaversCompareUtil.compareObject(base.getFinance(), target.getFinance(), IGNORED_DIFF_FIELDS.getOrDefault("finance", Set.of())));
        // 收款计划
        diffFields.put("collectionPlans", BeanJaversCompareUtil.compareList(base.getCollectionPlans(), target.getCollectionPlans(),
                BizExportOrderCollectionPlan::new, IGNORED_DIFF_FIELDS.getOrDefault("collectionPlans", Set.of())));
        // 译文信息
        diffFields.put("definition", BeanJaversCompareUtil.compareObject(base.getDefinition(), target.getDefinition(), IGNORED_DIFF_FIELDS.getOrDefault("definition", Set.of())));
        return diffFields;
    }

    /**
     * 构建内销订单差异字段Map
     */
    private Map<String, Object> buildDomesticDiffFields(BizDomesticOrderDetailVo base,
                                                        BizDomesticOrderDetailVo target) {
        Map<String, Object> diffFields = new LinkedHashMap<>();

        // 基础信息
        diffFields.put("orderBase", BeanJaversCompareUtil.compareObject(base.getOrderBase(), target.getOrderBase(), IGNORED_DIFF_FIELDS.getOrDefault("base", Set.of())));
        // 费用信息
        diffFields.put("orderCosts", BeanJaversCompareUtil.compareList(base.getOrderCosts(), target.getOrderCosts(),
                BizCost::new, IGNORED_DIFF_FIELDS.getOrDefault("orderCosts", Set.of())));
        // 交易信息
        diffFields.put("orderTrade", BeanJaversCompareUtil.compareObject(base.getOrderTrade(), target.getOrderTrade(), IGNORED_DIFF_FIELDS.getOrDefault("orderTrade", Set.of())));
        // 财务信息
        diffFields.put("financialInfo", BeanJaversCompareUtil.compareObject(base.getFinancialInfo(), target.getFinancialInfo(), IGNORED_DIFF_FIELDS.getOrDefault("financialInfo", Set.of())));
        // 收款计划
        diffFields.put("collectionPlans", BeanJaversCompareUtil.compareList(base.getCollectionPlans(), target.getCollectionPlans(),
                BizDomesticOrderCollectionPlan::new, IGNORED_DIFF_FIELDS.getOrDefault("collectionPlans", Set.of())));
        return diffFields;
    }


    /**
     * 出口产品对比字段集
     */
//    private static final Set<String> EXPORT_PRODUCT_COMPARE_FIELDS = Set.of(
//            "pdCode", "pdCnName", "pdCnModel", "specsCnName", "meterUnitName",
//            "unitPrice", "orderAmount", "currencyName",
//            "quantity", "remark", "packageModes", "packageCount", "packageUnit",
//            "giveawayCount", "stockUp", "productType", "overshortRatio", "pdMainPath"
//    );
    private static final Set<String> EXPORT_PRODUCT_COMPARE_FIELDS = Arrays.stream(ReflectUtil.getFields(BizExportOrderProductDetailRespVo.class))
            .map(Field::getName)
            .collect(Collectors.toSet());

    /**
     * 内销产品对比字段集
     */
//    private static final Set<String> DOMESTIC_PRODUCT_COMPARE_FIELDS = Set.of(
//            "pdCode", "pdCnName", "pdCnModel", "specsCnName", "meterUnitName", "count",
//            "unitPrice", "orderAmount", "currencyName", "availableStock",
//            "quantity", "remark", "packageModes", "packageCount", "packageUnit",
//            "giveawayCount", "stockUp", "productType", "overShortRatio", "pdMainPath"
//    );
    private static final Set<String> DOMESTIC_PRODUCT_COMPARE_FIELDS = Arrays.stream(ReflectUtil.getFields(BizDomesticOrderProductDetailRespVo.class))
            .map(Field::getName)
            .collect(Collectors.toSet());

    /**
     * 构建出口产品差异Map（按 pdId 匹配）
     */
    private Map<Long, Map<String, Boolean>> buildExportProductDiffFields(
            List<BizExportOrderProductDetailRespVo> currentPageProducts,
            Map<Long, BizExportOrderProductDetailRespVo> oppositePdMap) {
        Map<Long, Map<String, Boolean>> diffMap = new HashMap<>(currentPageProducts.size());
        for (BizExportOrderProduct current : currentPageProducts) {
            Long pdId = current.getPdId();
            BizExportOrderProduct opposite = (pdId != null) ? oppositePdMap.get(pdId) : null;

            Map<String, Boolean> diffFields = new HashMap<>();
            if (opposite == null) {
                for (String field : EXPORT_PRODUCT_COMPARE_FIELDS) {
                    diffFields.put(field, true);
                }
            } else {
                Diff diff = JaversUtils.compare(opposite, current);
                for (ValueChange change : diff.getChangesByType(ValueChange.class)) {
                    String fieldName = change.getPropertyName();
                    if (EXPORT_PRODUCT_COMPARE_FIELDS.contains(fieldName)) {
                        diffFields.put(fieldName, true);
                    }
                }
            }

            if (!diffFields.isEmpty()) {
                diffMap.put(current.getId(), diffFields);
            }
        }
        return diffMap;
    }

    /**
     * 构建内销产品差异Map（按 pdId 匹配）
     */
    private Map<Long, Map<String, Boolean>> buildDomesticProductDiffFields(
            List<BizDomesticOrderProductDetailRespVo> currentPageProducts,
            Map<Long, BizDomesticOrderProductDetailRespVo> oppositePdMap) {
        Map<Long, Map<String, Boolean>> diffMap = new HashMap<>(currentPageProducts.size());
        for (BizDomesticOrderProduct current : currentPageProducts) {
            Long pdId = current.getPdId();
            BizDomesticOrderProduct opposite = (pdId != null) ? oppositePdMap.get(pdId) : null;

            Map<String, Boolean> diffFields = new HashMap<>();
            if (opposite == null) {
                for (String field : DOMESTIC_PRODUCT_COMPARE_FIELDS) {
                    diffFields.put(field, true);
                }
            } else {
                Diff diff = JaversUtils.compare(opposite, current);
                for (ValueChange change : diff.getChangesByType(ValueChange.class)) {
                    String fieldName = change.getPropertyName();
                    if (DOMESTIC_PRODUCT_COMPARE_FIELDS.contains(fieldName)) {
                        diffFields.put(fieldName, true);
                    }
                }
            }

            if (!diffFields.isEmpty()) {
                diffMap.put(current.getId(), diffFields);
            }
        }
        return diffMap;
    }

    /**
     * 构建 pdId → ExportProduct Map
     */
    private Map<Long, BizExportOrderProductDetailRespVo> buildExportPdIdMap(List<BizExportOrderProductDetailRespVo> products) {
        Map<Long, BizExportOrderProductDetailRespVo> map = new HashMap<>(products.size());
        for (BizExportOrderProductDetailRespVo product : products) {
            if (product.getPdId() != null) {
                map.put(product.getPdId(), product);
            }
        }
        return map;
    }

    /**
     * 构建 pdId → DomesticProduct Map
     */
    private Map<Long, BizDomesticOrderProductDetailRespVo> buildDomesticPdIdMap(List<BizDomesticOrderProductDetailRespVo> products) {
        Map<Long, BizDomesticOrderProductDetailRespVo> map = new HashMap<>(products.size());
        for (BizDomesticOrderProductDetailRespVo product : products) {
            if (product.getPdId() != null) {
                map.put(product.getPdId(), product);
            }
        }
        return map;
    }

    /**
     * 手动分页（从全量列表中截取指定页数据）
     */
    private <T> Page<T> manualPage(List<T> all, int pageNum, int pageSize) {
        Page<T> page = new Page<>(pageNum, pageSize);
        page.setTotal(all.size());
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, all.size());
        if (start < all.size()) {
            page.setRecords(all.subList(start, end));
        } else {
            page.setRecords(new ArrayList<>());
        }
        return page;
    }

    /**
     * 变更单局部变更
     *
     * @param partialVo 局部变更参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartial(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(partialVo.getId());
        if (!Set.of("changeReason", "remark").containsAll(partialVo.getFieldMap().keySet())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, partialVo.getId(), "不允许局部修改销售来源、版本或状态");
        }
        UpdateWrapper<BizSaleOrderChange> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizSaleOrderChange.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }
}
