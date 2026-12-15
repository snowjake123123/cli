package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizAfterSalesOrderMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizAfterSaleOrderOtherStatusEnum;
import com.huake.erp.business.enums.BizAfterSaleTypeEnum;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.BizSupplySkuFillBasisEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.util.OriginalCustomerIdUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizAfterSalesOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizAfterSalesOrderListReq;
import com.huake.erp.business.vo.req.BizAfterSalesOrderUpsertReqVo;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSelectSkuProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSkuItemReq;
import com.huake.erp.business.vo.req.BizAfterSalesSpuItemReq;
import com.huake.erp.business.vo.req.OrderPriceTransmissionVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanVo;
import com.huake.erp.business.vo.resp.AfterSalesProductForSaleOrderRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSkuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesIsGenerateVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderDetailVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListProductRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListResp;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSkuRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSpuRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderSaveResp;
import com.huake.erp.business.vo.resp.trace.BizRefundInfoForSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizReturnInfoForSaleAfterTraceVo;
import com.huake.erp.business.vo.resp.trace.BizSaleAfterTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.service.FmsRefundApplyBillService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.req.FmsRefundApplyBillBaseVo;
import com.huake.erp.fms.vo.req.FmsRefundRecordPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.fms.vo.resp.FmsRefundRecordRespVo;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.follower.service.FollowerConfigService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBankAccountReqVo;
import com.huake.erp.model.system.vo.resp.SysBankAccountPageVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliverySkuSendNumRespVo;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 售后服务单(BizAfterSalesOrder)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Service("bizAfterSalesOrderService")
@FileObjTypeData(objType = {FileObjTypeEnum.CHAT_MESSAGE_FILE})
@Slf4j
public class BizAfterSalesOrderService extends ServiceImpl<BizAfterSalesOrderMapper, BizAfterSalesOrder> implements IFileObjService {

    @Resource
    private BizAfterSalesOrderService selfService;
    @Resource
    private BizAfterSalesOrderProductSpuService bizAfterSalesOrderProductSpuService;
    @Resource
    private BizChatGroupService chatGroupService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private ProcessOperation processOperation;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private FmsRefundApplyBillService refundApplyBillService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizAutoGenerationOrderService bizAutoGenerationOrderService;
    @Resource
    private BizSupplyPlanService bizSupplyPlanService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FollowerConfigService followerConfigService;
    @Resource
    private SysBankAccountService sysBankAccountService;
    @Resource
    private FmsRefundApplyBillService fmsRefundApplyBillService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;

    /**
     * 查询已完成的售后服务单
     *
     * @return 查询结果
     */
    public List<SourceBillVo> getCompletedAfterSalesOrders() {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user != null) {
            return baseMapper.getCompletedAfterSalesOrders(user.getOrgId());
        }
        return new ArrayList<>();
    }

    /**
     * 列表-分页查询
     *
     * @return 查询结果
     */
    public BaseResult<Page<BizAfterSalesOrderListResp>> pageAll(BizAfterSalesOrderListReq req) {
        Page<BizAfterSalesOrderListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        ReqParamUtil.formatSort(req, BizAfterSalesOrderListResp.class);
        if (Objects.nonNull(req.getStartTime()) && Objects.nonNull(req.getEndTime())) {
            req.setEndTime(DateUtil.offsetDay(req.getEndTime(), 1));
        }
        req.setCurrentUserId(SecurityUtil.getUser().getUserId());
        return BaseResult.ofSuccess(baseMapper.pageAll(req, page));
    }

    public BaseResult<Page<BizAfterSalesOrderListProductRespVo>> productPageForList(Long billId, PageVO pageVO) {
        return bizAfterSalesOrderProductSpuService.getProductPageForList(billId, pageVO);
    }

    /**
     * 删除
     *
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        //如果所选单据的审核状态为待审核、审核通过时，点击“删除”按钮，弹出报错提示框：“所选单据不能删除！”
        List<BizAfterSalesOrder> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizAfterSalesOrder>()
                .in(BizAfterSalesOrder::getId, idList));
        long unDelCount = orderBases.stream().filter(item -> ObjectUtil.isNull(item.getFlowState())
                || ObjectUtil.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                || ObjectUtil.equals(item.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                || ObjectUtil.equals(item.getFlowState(), PcsFlowStateEnum.AGREED.getCode())).count();
        if (unDelCount > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_STATUS_ERROR);
        }

        List<String> billCodeList = this.baseMapper.getCannotBeDelete(idList);
        if (CollUtil.isNotEmpty(billCodeList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39484,
                    CollUtil.join(billCodeList, StrPool.COMMA));
        }

        // 逻辑删除单据信息
        selfService.update(new LambdaUpdateWrapper<BizAfterSalesOrder>()
                .in(BizAfterSalesOrder::getId, idList)
                .set(BizAfterSalesOrder::getDeleteFlag, true));

        // 删除对应的产品信息
        bizAfterSalesOrderProductSpuService.deleteAllByBillIds(idList);
        // 删除溯源记录
        orderTraceService.delete(idList);
        // 删除内部备注
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());

        // 删除关联附件
        sysFileService.deleteFileByObjIds(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 保存
     *
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizAfterSalesOrderSaveResp> upsert(BizAfterSalesOrderUpsertReqVo req, Long instanceId) {
        // 退货数量不能大于出运数量
        if (CollUtil.isEmpty(req.getProductList())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PRODUCT_INFORMATION_CANNOT_BE_EMPTY);
        }
        List<BizAfterSalesSpuItemReq> productList = req.getProductList();
        for (BizAfterSalesSpuItemReq item : productList) {
            if (item.getSkuItemList() == null || CollUtil.isEmpty(item.getSkuItemList())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.PRODUCT_INFORMATION_HAS_NOT_BEEN_DETAILED);
            }
        }

        BizAfterSalesOrder base = req.getBase();
        // 修改单据时记录原单据状态（用于运输方案可编辑状态校验）
        Integer oldBillStatus = null;
        // 如果是修改的单子，先删除原来的溯源
        if (Objects.nonNull(base.getId())) {
            BizAfterSalesOrder afterSalesOrder = getById(base.getId());
            oldBillStatus = afterSalesOrder.getBillStatus();
            wmsOrderTraceService.delete(BizSourceBillTypeEnum.AFTER_SALES_ORDER, afterSalesOrder.getId(),
                    afterSalesOrder.getBillCode(), afterSalesOrder.getSourceBillId());
        }

        for (BizAfterSalesSpuItemReq spuItemReq : productList) {
            Integer source = spuItemReq.getSource();
            if (source == null || source != 1) {
                continue;
            }

            // 新增本单产品，如果是退货，需要校验退货数量（退货数量 <= 已经出运数量），仅本单校验，与其余单据无关
            List<BizAfterSalesSkuItemReq> skuItemList = spuItemReq.getSkuItemList();
            for (BizAfterSalesSkuItemReq newSkuProduct : skuItemList) {
                BigDecimal outSendNum = newSkuProduct.getOutSendNum();
                BigDecimal returnQuantity = newSkuProduct.getReturnQuantity();
                if (ObjectUtil.isNotNull(returnQuantity)) {
                    // 1. 无出库数量 → 不能退货
                    if (ObjectUtil.isNull(outSendNum)) {
                        return BaseResult.ofFail(BusinessCenterErrorCode.SELECTED_PRODUCT_HAS_NO_SHIPMENT_QUANTITY_AND_CANNOT_RETURNED);
                    }
                    // 2. 退货数量 > 出库数量 → 不允许
                    if (returnQuantity.compareTo(outSendNum) > 0) {
                        return BaseResult.ofFail(BusinessCenterErrorCode.RETURN_QUANTITY_CANNOT_EXCEED_THE_SHIPMENT_QUANTITY);
                    }
                }
            }
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        if (BizCommonCheckUtils.isNewOrder(base.getId())) {
            List<BizAfterSalesOrder> bizAfterSalesOrders = baseMapper.selectList(new LambdaQueryWrapper<BizAfterSalesOrder>()
                    .in(BizAfterSalesOrder::getBillStatus,
                            CollUtil.newArrayList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()))
                    .eq(BizAfterSalesOrder::getSourceBillId, base.getSourceBillId())
                    .eq(BizAfterSalesOrder::getSourceBillType, base.getSourceBillType())
                    .eq(BizAfterSalesOrder::getDeleteFlag, 0));
            if (CollUtil.isNotEmpty(bizAfterSalesOrders)) {
                String codeStr = bizAfterSalesOrders.stream().map(BizAfterSalesOrder::getBillCode)
                        .collect(Collectors.joining(","));
                log.error("该销售订单存在未完成或执行中的售后服务单：" + codeStr);
                return BaseResult.ofFail(BusinessCenterErrorCode.THERE_ARE_UNFINISHED_OR_ONGOING_DOCUMENTS);
            }
            baseSaveHandle(base, user);
        } else {
            baseUpdateHandle(base);
        }
        if (ObjectUtil.isNotNull(instanceId)) {
            base.setInstanceId(instanceId);
        }
        base.setUpdateBy(user.getUserId());
        base.setUpdateName(user.getRealName());
        base.setUpdateTime(new Date());
        // 处理产品信息
        handleProducts(req, base);

        this.saveOrUpdate(base);

        // 处理运输方案卡片（随单保存，售后生成供货计划→出运计划时继承）
        handleTransPlanCard(req.getTransPlanCard(), base, oldBillStatus);

        // 构建返回参数
        BizChatGroup chatGroup = chatGroupService.selectChatGroupByBillId(base.getId());
        BizAfterSalesOrderSaveResp resp = new BizAfterSalesOrderSaveResp();
        resp.setId(base.getId());
        resp.setOrderCode(base.getBillCode());
        resp.setChatGroupId(chatGroup.getGroupId());

        // 添加订单溯源
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.AFTER_SALES_ORDER, resp.getId(),
                resp.getOrderCode(), base.getSourceBillId());
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 已完成/已关闭/已作废的售后单运输方案锁定，不可修改
     */
    private static final List<Integer> TRANS_PLAN_LOCKED_STATUS = CollUtil.newArrayList(
            BizOrderStatusEnum.COMPLETED.getValue(),
            BizOrderStatusEnum.CLOSED.getValue(),
            BizOrderStatusEnum.CANCELLED.getValue());

    /**
     * 处理售后服务单运输方案卡片（随单保存）
     * <p>规则（GGXM-4364）：售后生成供货计划单→出运计划单时继承本单维护的运输方案；
     * 仅未完成/执行中状态可维护，已完成/已关闭/已作废只读（内容一致的原样回传静默跳过）。</p>
     *
     * @param transPlanCard 运输方案卡片（可为空，为空时不处理）
     * @param base          售后服务单
     * @param oldBillStatus 修改前单据状态（新增时为 null）
     */
    private void handleTransPlanCard(BizOrderTransPlanCard transPlanCard, BizAfterSalesOrder base, Integer oldBillStatus) {
        if (Objects.isNull(transPlanCard)) {
            return;
        }
        // 终态单据：运输方案不可修改；与现有方案内容一致时视为原样回传，直接跳过
        if (Objects.nonNull(oldBillStatus) && TRANS_PLAN_LOCKED_STATUS.contains(oldBillStatus)) {
            BizOrderTransPlanCard oldCard = bizOrderTransPlanService.getTransPlanByBillId(base.getId());
            List<BizOrderTransPlan> oldPlans = Objects.isNull(oldCard) || CollUtil.isEmpty(oldCard.getTransPlans())
                    ? Collections.emptyList() : oldCard.getTransPlans();
            List<BizOrderTransPlan> newPlans = CollUtil.isEmpty(transPlanCard.getTransPlans())
                    ? Collections.emptyList() : transPlanCard.getTransPlans();
            if (BizOrderTransPlan.diffToStringsEqual(oldPlans, newPlans)) {
                throw new ServiceException(BusinessCenterErrorCode.E39485,
                        BizSourceBillTypeEnum.AFTER_SALES_ORDER.getDesc(), base.getBillCode());
            }
            return;
        }
        // 客户收货地址最多一个（与出运计划单等单据口径一致）
        long customerAddressCount = CollUtil.emptyIfNull(transPlanCard.getTransPlans()).stream()
                .filter(plan -> Objects.equals(BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue(), plan.getTransportationModeId()))
                .count();
        if (customerAddressCount > NumberConstants.INTEGER_ONE) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_TRANS_PLAN_ADDRESS_NOT_ONE);
        }
        // 绑定到售后单并保存（cardId 置空由 transPlanManage 按 billId 复用已有卡片，支持增量增删改）
        transPlanCard.setCardId(null);
        transPlanCard.setBillId(base.getId());
        transPlanCard.setBillType(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        transPlanCard.setBillCode(base.getBillCode());
        transPlanCard.setIsFromSaleOrder(Boolean.FALSE);
        transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
        bizOrderTransPlanService.transPlanManage(transPlanCard);
    }

    private void handleProducts(BizAfterSalesOrderUpsertReqVo req, BizAfterSalesOrder base) {
        // 已完成的售后单产品不允许修改
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(base.getBillStatus())) {
            return;
        }

        List<BizAfterSalesSpuItemReq> spuList = req.getProductList();
        if (CollUtil.isEmpty(spuList)) {
            return;
        }

        bizAfterSalesOrderProductSpuService.handleSpuAndSkuProducts(base.getId(), spuList, base.getOrgId(), base.getTenantId());

        // 处理基础数据中的各种状态
        // 发货状态
        boolean hasNeedShipping = spuList.stream()
                .flatMap(spu -> spu.getSkuItemList().stream())
                .map(BizAfterSalesSkuItemReq::getAfterSalesCode)
                .anyMatch(code -> {
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(code);
                    return typeEnum != null && typeEnum.isNeedShipping();
                });

        base.setShippingStatus(hasNeedShipping
                ? BizAfterSaleOrderOtherStatusEnum.UN_GENERATE.getCode()
                : BizAfterSaleOrderOtherStatusEnum.NAN.getCode());

        // 退货状态
        boolean hasNeedReturn = spuList.stream()
                .flatMap(spu -> spu.getSkuItemList().stream())
                .map(BizAfterSalesSkuItemReq::getAfterSalesCode)
                .anyMatch(code -> {
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(code);
                    return typeEnum != null && typeEnum.isNeedReturn();
                });

        base.setReturnStatus(hasNeedReturn
                ? BizAfterSaleOrderOtherStatusEnum.UN_GENERATE.getCode()
                : BizAfterSaleOrderOtherStatusEnum.NAN.getCode());

        // 退款状态
        boolean hasNeedRefund = spuList.stream()
                .flatMap(spu -> spu.getSkuItemList().stream())
                .map(BizAfterSalesSkuItemReq::getAfterSalesCode)
                .anyMatch(code -> {
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(code);
                    return typeEnum != null && typeEnum.isNeedRefund();
                });

        base.setRefundStatus(hasNeedRefund
                ? BizAfterSaleOrderOtherStatusEnum.UN_GENERATE.getCode()
                : BizAfterSaleOrderOtherStatusEnum.NAN.getCode());
        // 单据状态
        if (BizOrderStatusEnum.EXECUTE.getValue().equals(base.getBillStatus())
                && BizAfterSaleOrderOtherStatusEnum.NAN.getCode().equals(base.getShippingStatus())
                && BizAfterSaleOrderOtherStatusEnum.NAN.getCode().equals(base.getReturnStatus())
                && BizAfterSaleOrderOtherStatusEnum.NAN.getCode().equals(base.getRefundStatus())) {
            base.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }

    }

    private void baseUpdateHandle(BizAfterSalesOrder base) {
        BizAfterSalesOrder old = getById(base.getId());
        if (CharSequenceUtil.isNotBlank(old.getEngineerIds())) {
            List<Long> lastEngineerIds = CollUtil.toList(old.getEngineerIds().split(StrPool.COMMA))
                    .stream()
                    .map(Long::valueOf)
                    .toList();

            // 成员变动
            changeChatMember(base, lastEngineerIds);
        }
    }

    private void baseSaveHandle(BizAfterSalesOrder base, SecurityUserInfo user) {
        // 填充基础信息
        long billId = IdWorker.getId();
        base.setId(billId);
        base.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(base.getSourceBillType()));
        if (ObjectUtil.isNull(base.getBillStatus())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.AFTER_SALES, BizSourceBillTypeEnum.AFTER_SALES_ORDER,
                base.getId(), base.getBillCode(), user.getOrgId(), user.getTenantId());
        base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        base.setBillDate(new Date());
        base.setCreateBy(user.getUserId());
        base.setCreateName(user.getRealName());
        base.setCreateTime(new Date());
        base.setOrgId(user.getOrgId());
        base.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());

        // 初始化聊天群组信息
        initChatGroup(base);
    }

    /**
     * 聊天群组成员变更
     *
     * @param base            售后服务单信息
     * @param lastEngineerIds 原成员ID
     */
    private void changeChatMember(BizAfterSalesOrder base, List<Long> lastEngineerIds) {
        // 成员变动
        if (CharSequenceUtil.isBlank(base.getEngineerIds())) {
            return;
        }
        List<Long> engineerIds = CollUtil.toList(base.getEngineerIds().split(StrPool.COMMA))
                .stream()
                .map(Long::valueOf)
                .toList();
        // 新增
        Set<Long> adds = new HashSet<>(CollUtil.subtract(engineerIds, lastEngineerIds));
        // 删除
        Set<Long> deletes = new HashSet<>(CollUtil.subtract(lastEngineerIds, engineerIds));
        chatGroupService.changeGroupMembers(base.getId(), adds, deletes);
    }


    /**
     * 初始化售后服务单聊天群组信息
     *
     * @param base 售后服务单信息
     */
    private void initChatGroup(BizAfterSalesOrder base) {
        BizChatGroup chatGroup = new BizChatGroup();
        chatGroup.setBillId(base.getId());
        chatGroup.setBillType(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        chatGroup.setCustomerId(base.getCustomerId());
        chatGroup.setOriginalCustomerId(base.getOriginalCustomerId());
        OriginalCustomerIdUtil.setOriginalCustomerId(chatGroup, BizChatGroup::getOriginalCustomerId,
                BizChatGroup::getCustomerId, BizChatGroup::setOriginalCustomerId);
        Set<Long> groupMembers = new HashSet<>();
        if (CharSequenceUtil.isNotBlank(base.getEngineerIds())) {
            List<Long> engineerIds = CollUtil.toList(base.getEngineerIds().split(StrPool.COMMA))
                    .stream()
                    .map(Long::valueOf)
                    .toList();
            groupMembers.addAll(engineerIds);
            groupMembers.add(base.getCreateBy());
        }
        chatGroupService.init(chatGroup, groupMembers);
    }

    /**
     * 详情查询
     *
     * @return 结果
     */
    public BaseResult<BizAfterSalesOrderDetailVo> getDetail(Long id) {
        BizAfterSalesOrderDetailVo vo = getDetailAndProduct(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(vo.getBase().getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        BizChatGroup chatGroup = chatGroupService.selectChatGroupByBillId(id);
        if (Objects.nonNull(chatGroup)) {
            vo.setChatGroupId(chatGroup.getGroupId());
        }
        return BaseResult.ofSuccess(vo);
    }

    public BizAfterSalesOrderDetailVo getDetailAndProduct(Long id) {
        // 基础信息
        BizAfterSalesOrder base = getBizAfterSalesOrderById(id);

        // 产品信息
        List<BizAfterSalesOrderProductSpuRespVo> detailProducts = bizAfterSalesOrderProductSpuService.getDetailProducts(id);

        BizAfterSalesOrderDetailVo vo = new BizAfterSalesOrderDetailVo();
        vo.setBase(base);
        vo.setProductList(detailProducts);
        // 运输方案卡片（售后编辑页/详情页展示，生成供货计划→出运计划时继承）
        vo.setTransPlanCard(bizOrderTransPlanService.getTransPlanByBillId(id));

        return vo;
    }

    /**
     * 根据ID获取业务售后订单
     *
     * @param id 唯一标识符
     * @return 业务售后订单对象
     * @throws ServiceException 如果所选数据不存在，则抛出该异常
     */
    public BizAfterSalesOrder getBizAfterSalesOrderById(Long id) {
        BizAfterSalesOrder base = this.getById(id);
        if (Objects.isNull(base) || Boolean.TRUE.equals(base.getDeleteFlag())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(base.getSourceBillType())) {
            BizDomesticOrderBase sourceOrderBase = domesticOrderBaseService.checkAndGetOrder(base.getSourceBillId());
            base.setSourceBillDate(sourceOrderBase.getOrderDate());
            base.setSourceOrderAmount(sourceOrderBase.getTotalOrderAmount());
            base.setSourceReceivedAmount(sourceOrderBase.getReceiptAmount());
            base.setSourceDeliveryDate(sourceOrderBase.getDeliveryDate());
            base.setSourceShipmentDate(sourceOrderBase.getShipmentDate());
            base.setSourceCustomerCountryName(sourceOrderBase.getCustomerCountryName());
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(base.getSourceBillType())) {
            BizExportOrderBase sourceOrderBase = exportOrderBaseService.checkAndGetOrder(base.getSourceBillId());
            base.setSourceBillDate(sourceOrderBase.getDocumentDate());
            base.setSourceOrderAmount(sourceOrderBase.getTotalOrderAmount());
            base.setSourceReceivedAmount(sourceOrderBase.getReceiptAmount());
            base.setSourceDeliveryDate(sourceOrderBase.getDeliveryDate());
            base.setSourceShipmentDate(sourceOrderBase.getShipmentDate());
            base.setSourceCustomerCountryName(sourceOrderBase.getCustomerCountryName());
        }
        return base;
    }

    /**
     * 付款申请单选单
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 选单列表
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVo) {
        return baseMapper.choiceBill(page, reqVo);
    }

    public Page<FmsOtherReceiptChoiceBillRespVo> choiceBillForOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page,
                                                                           FmsOtherReceiptChoiceBillPageVo reqVo) {
        return baseMapper.choiceBillForOtherReceipt(page, reqVo);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<BizAfterSalesOrder> manages = this.list(new LambdaQueryWrapper<BizAfterSalesOrder>()
                .in(BizAfterSalesOrder::getId, ids));
        for (BizAfterSalesOrder info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }


    /**
     * 查询销售订单售后服务单数量 (退款申请单、售后服务单、销售退货单、采购|生产退货单)
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @param isClose         是否关闭订单 (销售订单关闭时不判断是否有售后服务单)
     * @return long
     */
    public long getAfterSaleOrderCount(List<Long> sourceOrderIds, Integer sourceOrderType, Boolean isClose) {
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            return getAfterSaleOrderCountByPurchase(sourceOrderIds);
        }
        return baseMapper.getAfterSaleOrderCount(sourceOrderIds, sourceOrderType, isClose);
    }

    /**
     * 查询销售订单是否有售后记录 （售后服务单、退款申请单、销售退货单）
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @return long
     */
    public long getAfterSaleOrderCount4Change(List<Long> sourceOrderIds, Integer sourceOrderType) {
        return baseMapper.getAfterSaleOrderCount4Change(sourceOrderIds, sourceOrderType);
    }


    /**
     * 查询采购订单是否有售后服务单 (采购退货单)
     *
     * @param sourceOrderIds 单据ID
     * @return long
     */
    public long getAfterSaleOrderCountByPurchase(List<Long> sourceOrderIds) {
        return baseMapper.getAfterSaleOrderCountByPurchase(sourceOrderIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<?> approve(BizAfterSalesOrderApprovalReqVo approvalReqVo) {
        BizAfterSalesOrderUpsertReqVo orderInfo = approvalReqVo.getOrderInfo();
        BaseResult<BizAfterSalesOrderSaveResp> save = upsert(orderInfo, approvalReqVo.getInstanceId());
        if (save.isSuccess()) {
            Long orderId = save.getData().getId();
            String orderCode = save.getData().getOrderCode();
            BizAfterSalesOrder bizAfterSalesOrder = baseMapper.selectById(orderId);
            processOperation.createProcess(getPcsSubmitParam(approvalReqVo.getInstanceId(), orderId, orderCode, bizAfterSalesOrder))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                    .setStateColumn(BizAfterSalesOrder::getFlowState)
                    .start();
            return BaseResult.ofSuccess(1);
        } else {
            return save;
        }
    }

    private PcsBizEventResult rejected(Long formId) {
        //修改订单审核状态为审核驳回
        update(new LambdaUpdateWrapper<BizAfterSalesOrder>()
                .set(BizAfterSalesOrder::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .eq(BizAfterSalesOrder::getId, formId));
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approved(Long formId) {
        update(new LambdaUpdateWrapper<BizAfterSalesOrder>()
                .set(BizAfterSalesOrder::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizAfterSalesOrder::getId, formId));
        return PcsBizEventResult.success();
    }

    public BaseResult<Object> cancel(Long id) {
        BizAfterSalesOrder orderBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 取消提交
        BaseResult<Object> cancelResult = processOperation.cancel(id);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }

        //修改订单状态为未完成
        orderBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        orderBase.setInstanceId(null);
        baseMapper.updateById(orderBase);

        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizAfterSalesOrderSaveResp> submit(@NotNull BizAfterSalesOrderApprovalReqVo approvalReqVo) {
        BizAfterSalesOrderUpsertReqVo orderInfo = approvalReqVo.getOrderInfo();
        Long id = orderInfo.getBase().getId();
        if (BizCommonCheckUtils.isNewOrder(id)) {
            // 如果开启审批，则不允许新增单据直接提交
            if (BizCommonCheckUtils.isEnableApproval(approvalReqVo.getInstanceId())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
        } else {
            BizAfterSalesOrder orderBase = baseMapper.selectById(id);
            if (ObjectUtil.isNull(orderBase)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            // 单据状态不为未完成不允许提交
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getBillStatus())
                    || PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowState())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
            }

            if (BizCommonCheckUtils.isEnableApproval(approvalReqVo.getInstanceId())) {
                // 开启审批流，未审核通过则不允许提交
                if (!PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowState())) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
                }
            }
        }

        // 校验需要发话的产品是否存在非在售产品
        // 产品列表
        List<BizAfterSalesSpuItemReq> productList = orderInfo.getProductList();
        // 校验产品中是否包含 补发的产品
        // 查询待补发产品：【需要补发且补发数量>0】的商品
        Set<Long> needShipPdIdSet = productList.stream()
                .filter(Objects::nonNull)
                // spu + sku配对，避免嵌套流性能问题
                .flatMap(spu -> {
                    List<BizAfterSalesSkuItemReq> skuList = spu.getSkuItemList();
                    if (Objects.isNull(skuList)) {
                        return Stream.empty();
                    }
                    return skuList.stream()
                            .filter(Objects::nonNull)
                            .map(sku -> Map.entry(spu, sku));
                })
                // 过滤符合补发条件的sku
                .filter(entry -> {
                    BizAfterSalesSkuItemReq sku = entry.getValue();
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(sku.getAfterSalesCode());
                    return typeEnum != null
                            && Boolean.TRUE.equals(typeEnum.isNeedShipping())
                            && sku.getReissueQuantity() != null
                            && sku.getReissueQuantity().compareTo(BigDecimal.ZERO) > 0;
                })
                // 提取SPU的pdId，去空
                .map(entry -> entry.getKey().getPdId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // 补发产品必须全部是在售状态
        List<Long> pdIdList = new ArrayList<>(needShipPdIdSet);
        if (CollUtil.isNotEmpty(pdIdList)) {
            List<PdInfoSpu> productListByPdIds = pdInfoSpuService.getProductListByPdIds(pdIdList);
            if (CollUtil.isNotEmpty(productListByPdIds)) {
                long unUsedPdCount = productListByPdIds.stream().filter(item -> item.getPdType() != 0).count();
                if (unUsedPdCount > 0) {
                    throw new ServiceException(BusinessCenterErrorCode.INCLUDING_UNUSED_PRODUCT, unUsedPdCount);
                }
            }
        }

        // 修改单据状态为执行中，并保存/修改 数据
        BizAfterSalesOrder base = orderInfo.getBase();
        base.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
        if (!BizCommonCheckUtils.isEnableApproval(approvalReqVo.getInstanceId())) {
            base.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
        }
        return upsert(orderInfo, approvalReqVo.getInstanceId());
    }

    public BaseResult<Boolean> isGenerateSaleReturn(BizAfterSalesIsGenerateVo isGenerateVo) {
        BizAfterSalesOrderDetailVo detailAndProductVo = getDetailAndProduct(isGenerateVo.getId());
        BizAfterSalesOrder base = detailAndProductVo.getBase();
        List<BizAfterSalesOrderProductSpuRespVo> productList = detailAndProductVo.getProductList();
        String billTypeName = BizSourceBillTypeEnum.getDescByValue(isGenerateVo.getBillType());
        // 判断订单状态
        if (base.getBillStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39406);
        }
        if (base.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CANCELLED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CLOSED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39407, billTypeName);
        }
        // 判断订单是否需要生成销售退货单/退款单
        if (isGenerateVo.getBillType().equals(BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue())) {
            // 判断单据下产品的售后类型
//            boolean anyMatch = productList.stream().anyMatch(product ->
//                    (product.getAfterSalesCode().equals(BizAfterSaleTypeEnum.WX.getCode()) ||
//                            product.getAfterSalesCode().equals(BizAfterSaleTypeEnum.THH.getCode()) ||
//                            product.getAfterSalesCode().equals(BizAfterSaleTypeEnum.JTH.getCode()) ||
//                            product.getAfterSalesCode().equals(BizAfterSaleTypeEnum.THTK.getCode())) &&
//                            Objects.nonNull(product.getReturnQuantity()) &&
//                            product.getReturnQuantity().compareTo(BigDecimal.ZERO) > 0
//            );
//            if (!anyMatch) {
//                throw new ServiceException(BusinessCenterErrorCode.E39408, base.getBillCode());
//            }
            // 过滤并分组新请求中的产品，只保留有退货数量的产品
//            Map<String, List<BizAfterSalesOrderProduct>> productSkuMap = productList.stream()
//                    .filter(item -> ObjectUtil.isNotNull(item.getReturnQuantity()) && item.getReturnQuantity().compareTo(BigDecimal.ZERO) > 0)
//                    .collect(Collectors.groupingBy(BizAfterSalesOrderProduct::getSkuPdCode));
            // 遍历本单据包含的产品信息，判断每一个产品是否满足条件
//            for (Map.Entry<String, List<BizAfterSalesOrderProduct>> entry : productSkuMap.entrySet()) {
//                String skuPdCode = entry.getKey();
//                List<BizAfterSalesOrderProduct> skuProducts = entry.getValue();
//                BigDecimal sentCount = skuProducts.get(0).getSentCount();
//                // 计算退货总量
//                BigDecimal returnCounts = skuProducts.stream().map(BizAfterSalesOrderProduct::getReturnQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
//                if (sentCount.compareTo(returnCounts) < 0) {
//                    throw new ServiceException(BusinessCenterErrorCode.E39409, skuPdCode);
//                }
//            }
            if (base.getReturnStatus() == 2 || base.getReturnStatus() == 3 || base.getReturnStatus() == 4) {
                throw new ServiceException(BusinessCenterErrorCode.E39410);
            }
        } else if (isGenerateVo.getBillType().equals(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue())) {
            // 判断单据下产品的售后类型
//            boolean anyMatch = productList.stream().anyMatch(product ->
//                    (product.getAfterSalesCode().equals(BizAfterSaleTypeEnum.JTK.getCode()) ||
//                            product.getAfterSalesCode().equals(BizAfterSaleTypeEnum.THTK.getCode()))
//            );
//            if (!anyMatch) {
//                throw new ServiceException(BusinessCenterErrorCode.E39411);
//            }
            if (base.getRefundStatus() == 2 || base.getRefundStatus() == 4) {
                throw new ServiceException(BusinessCenterErrorCode.E39412);
            }
            Long sourceBillId = base.getSourceBillId();
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(base.getSourceBillType())) {
                BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(sourceBillId);
                if (Objects.equals(domesticOrderBase.getReceiptStatus(), BizOrderCollectionStatusEnum.UN_COLLECTION.getValue())) {
                    throw new ServiceException(BusinessCenterErrorCode.E39413);
                }
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(base.getSourceBillType())) {
                BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(sourceBillId);
                if (Objects.equals(exportOrderBase.getReceiptStatus(), BizOrderCollectionStatusEnum.UN_COLLECTION.getValue())) {
                    throw new ServiceException(BusinessCenterErrorCode.E39413);
                }
            }
            // 获取已退款金额
            FmsRefundRecordPageVo fmsRefundRecordPageVo = new FmsRefundRecordPageVo();
            fmsRefundRecordPageVo.setId(null);
            fmsRefundRecordPageVo.setRelationId(sourceBillId);
            List<FmsRefundRecordRespVo> refundRecordRespVos = refundApplyBillService.listRefundRecord(fmsRefundRecordPageVo);
            if (CollUtil.isNotEmpty(refundRecordRespVos)) {
                BigDecimal refundedAmounts = refundRecordRespVos.stream().map(FmsRefundRecordRespVo::getRefundAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (refundedAmounts.compareTo(base.getSourceOrderAmount()) >= 0) {
                    throw new ServiceException(BusinessCenterErrorCode.E39414);
                }
            }
        }
        return BaseResult.ofSuccess(true);
    }

    /**
     * 修改出运状态
     *
     * @param afterSalesOrderId 售后单id
     * @param shippingStatus    出运状态
     */
    public void updateAfterOrderShippingStatus(Long afterSalesOrderId, Integer shippingStatus) {
        // 原子操作更新单据状态，防止并发异常修改
        baseMapper.updateShippingStatusAndCalcBillStatus(afterSalesOrderId, shippingStatus,
                BizAfterSaleOrderOtherStatusEnum.NAN.getCode(), BizAfterSaleOrderOtherStatusEnum.ALL.getCode(), BizOrderStatusEnum.COMPLETED.getValue());
    }

    public void updateAfterOrderRefundStatus(Long afterSalesOrderId, Integer refundStatus) {
        // 原子操作更新单据状态，防止并发异常修改
        baseMapper.updateRefundStatusAndCalcBillStatus(afterSalesOrderId, refundStatus,
                BizAfterSaleOrderOtherStatusEnum.NAN.getCode(), BizAfterSaleOrderOtherStatusEnum.ALL.getCode(), BizOrderStatusEnum.COMPLETED.getValue());
    }

    /**
     * 修改出运状态
     *
     * @param afterSalesOrder   售后单
     * @param afterSalesOrderId 售后单id
     * @param shippingStatus    出运状态
     * @param returnStatus      退货状态
     * @param refundStatus      退款状态
     */
    public void updateAfterOrderRelationStatus(BizAfterSalesOrder afterSalesOrder, Long afterSalesOrderId,
                                               Integer shippingStatus, Integer returnStatus, Integer refundStatus) {
        if (ObjectUtil.isNull(afterSalesOrder)) {
            afterSalesOrder = baseMapper.selectById(afterSalesOrderId);
        }
        if (Objects.nonNull(shippingStatus)) {
            afterSalesOrder.setShippingStatus(shippingStatus);
        }
        if (Objects.nonNull(returnStatus)) {
            afterSalesOrder.setReturnStatus(returnStatus);
        }
        if (Objects.nonNull(refundStatus)) {
            afterSalesOrder.setRefundStatus(refundStatus);
        }
        updateOrderStatus(afterSalesOrder);
    }

    /**
     * 修改订单状态
     *
     * @param afterSalesOrder 售后服务单
     */
    private void updateOrderStatus(BizAfterSalesOrder afterSalesOrder) {
        List<Integer> integers = CollUtil.newArrayList(BizAfterSaleOrderOtherStatusEnum.NAN.getCode(), BizAfterSaleOrderOtherStatusEnum.ALL.getCode());
        if (integers.contains(afterSalesOrder.getShippingStatus())
                && integers.contains(afterSalesOrder.getReturnStatus())
                && integers.contains(afterSalesOrder.getRefundStatus())) {
            afterSalesOrder.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        baseMapper.updateById(afterSalesOrder);
    }

    /**
     * 获取流程参数
     *
     * @param instanceId         流程ID
     * @param orderId            订单ID
     * @param orderCode          订单编码
     * @param bizAfterSalesOrder 订单信息
     * @return 流程参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long instanceId, Long orderId, String orderCode, BizAfterSalesOrder bizAfterSalesOrder) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(orderId);
        p.setFormCode(orderCode);
        p.setPreparedBy(bizAfterSalesOrder.getCreateBy());
        p.setPreparedName(bizAfterSalesOrder.getCreateName());
        p.setBillDate(bizAfterSalesOrder.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        p.setBizFormData(bizAfterSalesOrder);
        return p;
    }

    /**
     * 根据销售订单查询未生成下游单据的售后服务单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    public List<BizSaleAfterTraceVo.ExcelInfo> getUnSubTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getUnSubTraceVoBySaleOrderId(orderId, orderType);
    }

    /**
     * 根据销售订单查询对应的售后服务单-其他单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    public List<BizSaleAfterTraceVo.ExcelInfo> getOtherTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getOtherTraceVoBySaleOrderId(orderId, orderType);
    }


    /**
     * 根据销售订单查询对应的售后服务单-销售退货单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    public List<BizSaleAfterTraceVo.ExcelInfo> getSaleReturnTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getSaleReturnTraceVoBySaleOrderId(orderId, orderType);
    }

    /**
     * 根据销售订单查询对应的售后服务单-供货计划单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    public List<BizSaleAfterTraceVo.ExcelInfo> getSupplyTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getSupplyTraceVoBySaleOrderId(orderId, orderType);
    }

    /**
     * 根据销售订单查询对应的售后服务单-出运计划单
     *
     * @param unSubTraceAfterSaleIds
     * @return
     */

    public List<BizSaleAfterTraceVo.ExcelInfo> getInvoiceTraceVoByAfterSaleOrderId(List<Long> unSubTraceAfterSaleIds) {
        if (CollUtil.isEmpty(unSubTraceAfterSaleIds)) {
            return Collections.emptyList();
        }
        return baseMapper.getInvoiceTraceVoByAfterSaleOrderId(unSubTraceAfterSaleIds);
    }

    /**
     * 根据销售订单查询对应的售后服务单-退款申请单
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    public List<BizSaleAfterTraceVo.ExcelInfo> getRefundApplyTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getRefundApplyTraceVoBySaleOrderId(orderId, orderType);
    }

    /**
     * 查询销售订单对应的售后服务单及其状态
     *
     * @param orderId   销售订单id
     * @param orderType 销售订单类型
     * @return
     */
    public List<BizAfterSalesOrder> getBizAfterSalesOrderBySaleId(Long orderId, Integer orderType) {
        return baseMapper.selectList(new LambdaQueryWrapper<BizAfterSalesOrder>()
                .eq(BizAfterSalesOrder::getSourceBillId, orderId)
                .eq(BizAfterSalesOrder::getSourceBillType, orderType)
                .eq(BizAfterSalesOrder::getDeleteFlag, 0));
    }

    /**
     * 通过售后服务单id查询退货单及入库单中包含的申请退货数量、实际退货数量
     *
     * @param afterSalesOrderIds 售后服务单id
     * @return
     */
    public List<BizReturnInfoForSaleAfterTraceVo> getReturnInfoByAfterSalesOrderIds(List<Long> afterSalesOrderIds) {
        return baseMapper.getReturnInfoByAfterSalesOrderIds(afterSalesOrderIds);
    }

    /**
     * 通过售后服务单id 查询是否存在关联的供货计划单
     *
     * @param afterSalesOrderIds 售后服务单id
     * @return
     */
    public List<BizSupplyPlanBase> getSupplyTraceVoByAfterSalesOrderIds(List<Long> afterSalesOrderIds) {
        return supplyPlanService.getBaseMapper().selectList(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .in(BizSupplyPlanBase::getSourceOrderId, afterSalesOrderIds)
                .eq(BizSupplyPlanBase::getSourceOrderType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())
                .eq(BizSupplyPlanBase::getDeleteFlag, 0));
    }

    /**
     * 通过售后服务单id 出运计划单中的出运状态
     *
     * @param afterSalesOrderIds 售后服务单id
     * @return
     */
    public List<WmsInvoiceBase> getReissueInfoByAfterSalesOrderIds(List<Long> afterSalesOrderIds) {
        return wmsInvoiceService.getBaseMapper().selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                .in(WmsInvoiceBase::getSourceOrderId, afterSalesOrderIds)
                .eq(WmsInvoiceBase::getSourceOrderType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())
                .eq(WmsInvoiceBase::getDeleteFlag, 0));
    }

    /**
     * 通过售后服务单id查询下游单据退款申请单及付款单中包含的申请退款金额、实际退款金额
     *
     * @param afterSalesOrderIds 售后服务单id
     * @return
     */
    public List<BizRefundInfoForSaleAfterTraceVo> getRefundInfoByAfterSalesOrderIds(List<Long> afterSalesOrderIds) {
        return baseMapper.getRefundInfoByAfterSalesOrderIds(afterSalesOrderIds);
    }

    public void paymentBillWriteOffProcessLogic(List<Long> afterSaleOrderIds) {
        List<BizAfterSalesOrder> afterSalesOrders = listByIds(afterSaleOrderIds);
        if (CollUtil.isEmpty(afterSalesOrders)) {
            return;
        }

        // 更新退款状态为未付款
        update(new LambdaUpdateWrapper<BizAfterSalesOrder>()
                .set(BizAfterSalesOrder::getRefundStatus, BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode())
                .in(BizAfterSalesOrder::getId, afterSaleOrderIds));
    }

    public List<BizAfterSalesOrder> getAfterSalesOrdersByOrderIdsAndStatus(List<Long> list, List<Integer> status) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(BizAfterSalesOrder.class)
                .in(BizAfterSalesOrder::getId, list)
                .in(BizAfterSalesOrder::getBillStatus, status)
                .eq(BizAfterSalesOrder::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }


    public BaseResult<Page<BizAfterSaleSpuProductSelectRespVo>> saleProductPageForSelect(BizAfterSalesSelectProductReq req) {
        // 获取当前选择销售订单对应的供货计划单
        List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()), req.getSaleId());
        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return BaseResult.ofSuccess(new Page<>());
        }
        List<Long> supplyPlanIds = wmsOrderTraces.stream().map(WmsOrderTrace::getOrderId).collect(Collectors.toList());
        // 过滤出只要已完成状态的
        List<Long> completeSupplyPlanIds = supplyPlanService.filterCompleteStatusIds(supplyPlanIds);
        if (CollUtil.isEmpty(completeSupplyPlanIds)) {
            return BaseResult.ofSuccess(new Page<>());
        }
        return bizAfterSalesOrderProductSpuService.saleProductPageForSelect(req, completeSupplyPlanIds);
    }

    public BaseResult<List<BizAfterSaleSkuProductSelectRespVo>> saleProductSkuPageForSelect(BizAfterSalesSelectSkuProductReq req) {
        // 获取当前选择销售订单对应的供货计划单
        List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue()), req.getSaleId());
        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<Long> supplyPlanIds = wmsOrderTraces.stream()
                .filter(wmsOrderTrace -> BizSourceBillTypeEnum.SUPPLY_PLAN.getValue().equals(wmsOrderTrace.getOrderType()))
                .map(WmsOrderTrace::getOrderId).collect(Collectors.toList());

        List<BizAfterSaleSkuProductSelectRespVo> skuProductSelectRespVos = bizAfterSalesOrderProductSpuService.saleProductSkuPageForSelect(req, supplyPlanIds);
        if (CollUtil.isEmpty(skuProductSelectRespVos)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 获取当前销售订单对应的销售出库单
        List<Long> outBoundSheetIds = wmsOrderTraces.stream()
                .filter(wmsOrderTrace -> BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue().equals(wmsOrderTrace.getOrderType()))
                .map(WmsOrderTrace::getOrderId).collect(Collectors.toList());

        List<Long> skuPdIds = skuProductSelectRespVos.stream().map(BizAfterSaleSkuProductSelectRespVo::getSkuPdId).toList();
        // 填充其余信息（供货商相关信息）
        List<PdSkuPageVo> skuInfoBySkuIds = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        Map<Long, PdSkuPageVo> skuMap = skuInfoBySkuIds.stream().collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, p -> p));


        // 填充出库单中已发货数量
        Map<Long, BigDecimal> skuPdSendNumMap;
        if (CollUtil.isEmpty(outBoundSheetIds)) {
            skuPdSendNumMap = skuPdIds.stream()
                    .collect(Collectors.toMap(Function.identity(), id -> BigDecimal.ZERO));
        } else {
            List<WmsOutboundDeliverySkuSendNumRespVo> skuProductSendNum = outboundDeliveryBaseService.getOutBoundSkuProductSendNum(outBoundSheetIds, skuPdIds);
            skuPdSendNumMap = skuProductSendNum.stream()
                    .collect(Collectors.groupingBy(
                            WmsOutboundDeliverySkuSendNumRespVo::getSkuPdId,
                            Collectors.reducing(
                                    BigDecimal.ZERO,
                                    WmsOutboundDeliverySkuSendNumRespVo::getSendNum,
                                    BigDecimal::add
                            )
                    ));
            // 补全无出库记录的skuPdId
            skuPdIds.forEach(id -> skuPdSendNumMap.putIfAbsent(id, BigDecimal.ZERO));
        }
        for (BizAfterSaleSkuProductSelectRespVo productSelectRespVo : skuProductSelectRespVos) {
            Long skuPdId = productSelectRespVo.getSkuPdId();
            productSelectRespVo.setOutSendNum(skuPdSendNumMap.getOrDefault(skuPdId, BigDecimal.ZERO));
            PdSkuPageVo pdSkuPageVo = skuMap.get(skuPdId);
            if (pdSkuPageVo != null) {
                productSelectRespVo.setSupplierId(pdSkuPageVo.getSupplierId());
                productSelectRespVo.setSupplierCode(pdSkuPageVo.getSupplierCode());
                productSelectRespVo.setSupplierName(pdSkuPageVo.getSupplierName());
                productSelectRespVo.setSupplierType(pdSkuPageVo.getSupplierType());
                productSelectRespVo.setSupplyGrade(pdSkuPageVo.getSupplyGrade());
                productSelectRespVo.setReplenishSpecs(pdSkuPageVo.getReplenishSpecs());
                productSelectRespVo.setManufacturerNo(pdSkuPageVo.getManufacturerNo());
                productSelectRespVo.setProductionCycle(pdSkuPageVo.getProductionCycle());
            }
        }

        return BaseResult.ofSuccess(skuProductSelectRespVos);
    }


    /**
     * 查询未使用的产品SPU分页列表（用于售后订单选择）
     *
     * @param req 产品查询请求参数，包含销售订单ID
     * @return BaseResult<Page < BizAfterSaleSpuProductSelectRespVo>> 返回SPU产品分页列表，
     * 已过滤掉供货计划单中已完成的产品
     */
    public BaseResult<Page<BizAfterSaleSpuProductSelectRespVo>> unUsedProductPageForSelect(BizAfterSalesSelectProductReq req) {
        // 获取当前选择销售订单对应的供货计划单已完成的spuPdId
        // 获取当前选择销售订单对应的供货计划单
        List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()), req.getSaleId());
        List<Long> needFilterPdIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(wmsOrderTraces)) {
            List<Long> supplyPlanIds = wmsOrderTraces.stream().map(WmsOrderTrace::getOrderId).collect(Collectors.toList());
            // 获取获取当前选择销售订单对应的供货计划单已完成的spuPdId
            List<Long> completeSupplyPlanPdIds = supplyPlanService.getCompletedSupplyPlanPdIds(supplyPlanIds);
            if (CollUtil.isEmpty(completeSupplyPlanPdIds)) {
                needFilterPdIds.addAll(completeSupplyPlanPdIds);
            }
        }
        // 获取所有的产品信息
        return BaseResult.ofSuccess(pdInfoSpuService.getOrgProductPageForSelect(req, needFilterPdIds));
    }


    /**
     * 查询未使用的产品SKU列表（用于售后订单选择）
     *
     * @param req SKU产品查询请求参数，包含产品ID
     * @return BaseResult<List < BizAfterSaleSkuProductSelectRespVo>> 返回SKU选择列表，
     * 列表中每个元素的发货数量初始化为0
     */
    public BaseResult<List<BizAfterSaleSkuProductSelectRespVo>> unUsedProductSkuPageForSelect(BizAfterSalesSelectSkuProductReq req) {
        if (req == null || req.getPdId() == null) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<PdSkuRespVo> skuRespVos = pdInfoSkuService.getSkuInfoByPdIds(Collections.singletonList(req.getPdId()));
        if (CollUtil.isEmpty(skuRespVos)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<BizAfterSaleSkuProductSelectRespVo> resultSkuList = skuRespVos.stream()
                .map(skuRespVo -> {
                    BizAfterSaleSkuProductSelectRespVo skuProductReq = new BizAfterSaleSkuProductSelectRespVo();
                    skuProductReq.setSkuPdId(skuRespVo.getSkuPdId());
                    skuProductReq.setSkuPdCode(skuRespVo.getSkuPdCode());
                    skuProductReq.setOutSendNum(BigDecimal.ZERO);
                    skuProductReq.setSupplierId(skuRespVo.getSupplierId());
                    skuProductReq.setSupplierCode(skuRespVo.getSupplierCode());
                    skuProductReq.setSupplierName(skuRespVo.getSupplierName());
                    skuProductReq.setSupplierType(skuRespVo.getSupplierType());
                    skuProductReq.setReplenishSpecs(skuRespVo.getReplenishSpecs());
                    skuProductReq.setManufacturerNo(skuRespVo.getManufacturerNo());
                    skuProductReq.setProductionCycle(skuRespVo.getProductionCycle());
                    return skuProductReq;
                })
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(resultSkuList);
    }

    public BaseResult<Object> validateGenerateSupplyPlan(Long id) {
        BizAfterSalesOrderDetailVo detailAndProductVo = getDetailAndProduct(id);
        BizAfterSalesOrder base = detailAndProductVo.getBase();
        // 判断订单状态
        if (base.getBillStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39406);
        }
        if (base.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CANCELLED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CLOSED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39407, BizSourceBillTypeEnum.SUPPLY_PLAN.getDesc());
        }

        // 产品列表
        List<BizAfterSalesOrderProductSpuRespVo> productList = detailAndProductVo.getProductList();
        // 校验产品中是否包含 补发的产品
        // 查询待补发产品：【需要补发且补发数量>0】的商品
        Set<Long> needShipPdIdSet = productList.stream()
                .filter(Objects::nonNull)
                // spu + sku配对，避免嵌套流性能问题
                .flatMap(spu -> {
                    List<BizAfterSalesOrderProductSkuRespVo> skuList = spu.getSkuItemList();
                    if (Objects.isNull(skuList)) {
                        return Stream.empty();
                    }
                    return skuList.stream()
                            .filter(Objects::nonNull)
                            .map(sku -> Map.entry(spu, sku));
                })
                // 过滤符合补发条件的sku
                .filter(entry -> {
                    BizAfterSalesOrderProductSkuRespVo sku = entry.getValue();
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(sku.getAfterSalesCode());
                    return typeEnum != null
                            && Boolean.TRUE.equals(typeEnum.isNeedShipping())
                            && sku.getReissueQuantity() != null
                            && sku.getReissueQuantity().compareTo(BigDecimal.ZERO) > 0;
                })
                // 提取SPU的pdId，去空
                .map(entry -> entry.getKey().getPdId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 判断是否有可补发商品
        boolean hasNeedShipping = !needShipPdIdSet.isEmpty();
        // 无可补发商品，抛异常
        if (!hasNeedShipping) {
            throw new ServiceException(BusinessCenterErrorCode.GENERATE_SHIPMENT_PLAN_FAILED, base.getBillCode());
        }

        if (base.getShippingStatus() == 2 || base.getShippingStatus() == 3 || base.getShippingStatus() == 4) {
            throw new ServiceException(BusinessCenterErrorCode.DO_NOT_REPEAT_GENERATION);
        }

        // 补发产品必须全部是在售状态
        List<Long> pdIdList = new ArrayList<>(needShipPdIdSet);
        List<PdInfoSpu> productListByPdIds = pdInfoSpuService.getProductListByPdIds(pdIdList);
        if (CollUtil.isNotEmpty(productListByPdIds)) {
            long unUsedPdCount = productListByPdIds.stream().filter(item -> item.getPdType() != 0).count();
            if (unUsedPdCount > 0) {
                throw new ServiceException(BusinessCenterErrorCode.INCLUDING_UNUSED_PRODUCT, unUsedPdCount);
            }
        }
        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Boolean> generateSupplyPlan(Long id) {
        // 查询现有的售后服务单
        // 基础信息
        BizAfterSalesOrder base = getBizAfterSalesOrderById(id);

        // 产品信息
        List<BizAfterSalesOrderProductSpuRespVo> detailProducts = bizAfterSalesOrderProductSpuService.getDetailProducts(id);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();

        BizSupplyPlanVo bizSupplyPlanVo = new BizSupplyPlanVo();

        // 构建供货计划单 新增参数
        BizSupplyPlanBase bizSupplyPlanBase = new BizSupplyPlanBase();
        bizSupplyPlanBase.setSaleType(base.getSaleType());
        bizSupplyPlanBase.setCustomerId(base.getCustomerId());
        bizSupplyPlanBase.setOriginalCustomerId(base.getOriginalCustomerId());
        bizSupplyPlanBase.setCustomerCode(base.getCustomerCode());
        bizSupplyPlanBase.setCustomerName(base.getCustomerName());
        bizSupplyPlanBase.setCreateBy(CommonConstants.SYSTEM_BY);
        bizSupplyPlanBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        // 源单信息
        bizSupplyPlanBase.setSourceOrderId(base.getId());
        bizSupplyPlanBase.setSourceOrderCode(base.getBillCode());
        bizSupplyPlanBase.setSourceOrderType(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        bizSupplyPlanBase.setSourceOrderBy(base.getCreateBy());
        bizSupplyPlanBase.setSourceOrderByName(base.getCreateName());
        bizSupplyPlanBase.setSaleOrderId(base.getSourceBillId());
        bizSupplyPlanBase.setSaleOrderCode(base.getSourceBillCode());
        bizSupplyPlanBase.setSaleOrderType(base.getSourceBillType());
        bizSupplyPlanBase.setSaleOrderBy(base.getSourceCreateBy());
        bizSupplyPlanBase.setSaleOrderByName(base.getSourceCreateName());

        bizSupplyPlanBase.setOrgId(simpleUser.getOrgId());
        bizSupplyPlanBase.setTenantId(simpleUser.getTenantId());
        bizSupplyPlanBase.setDeliveryDate(base.getSourceDeliveryDate());
        bizSupplyPlanBase.setCurrencyId(base.getCurrencyId());
        bizSupplyPlanBase.setCurrencyName(base.getCurrencyName());
        bizSupplyPlanBase.setShipmentDate(base.getSourceShipmentDate());
        bizSupplyPlanBase.setCustomerCountry(base.getSourceCustomerCountryName());

        // 设置跟单员信息
        if (followerConfigService.isConfigEnabledAndBillTypeInScope(simpleUser.getOrgId(), simpleUser.getTenantId(),
                base.getSourceBillType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
            if (base.getSourceBillType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.getById(base.getSourceBillId());
                bizSupplyPlanBase.setFollowerId(domesticOrderBase == null ? null : domesticOrderBase.getFollowerId());
            } else if (base.getSourceBillType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                BizExportOrderBase exportOrderBase = exportOrderBaseService.getById(base.getSourceBillId());
                bizSupplyPlanBase.setFollowerId(exportOrderBase == null ? null : exportOrderBase.getFollowerId());
            }
        }

        bizSupplyPlanVo.setSupplyPlanBase(bizSupplyPlanBase);

        // 构建产品信息
        // 过滤出本单产品中需要发货的产品（sku补发数量大于0）
        List<BizSupplyPlanProduct> pdEntities = new ArrayList<>();
        for (BizAfterSalesOrderProductSpuRespVo detailProduct : detailProducts) {
            BizSupplyPlanProduct supplyPlanProduct = new BizSupplyPlanProduct();
            Boolean spuCreated = Boolean.FALSE;
            List<BizAfterSalesOrderProductSkuRespVo> skuItemList = detailProduct.getSkuItemList();
            if (skuItemList == null) {
                continue;
            }

            List<BizSupplyPlanProductSku> skuList = new ArrayList<>();
            for (BizAfterSalesOrderProductSkuRespVo skuRespVo : skuItemList) {
                if (skuRespVo.getReissueQuantity().compareTo(BigDecimal.ZERO) > 0) {
                    if (Boolean.FALSE.equals(spuCreated)) {
                        supplyPlanProduct.setProductId(IdWorker.getId());
                        supplyPlanProduct.setSpuSnapshotId(detailProduct.getSpuSnapshotId());
                        supplyPlanProduct.setPdId(detailProduct.getPdId());
                        supplyPlanProduct.setPdCode(detailProduct.getPdCode());
                        supplyPlanProduct.setPdCnName(detailProduct.getPdCnName());
                        supplyPlanProduct.setPdCnModel(detailProduct.getPdCnModel());
                        supplyPlanProduct.setSpecsCnName(detailProduct.getSpecsCnName());
                        supplyPlanProduct.setMeterUnitName(detailProduct.getMeterUnitName());
                        supplyPlanProduct.setMeterUnitSymbol(detailProduct.getMeterUnitSymbol());
                        supplyPlanProduct.setUnitPrice(BigDecimal.ZERO);

                        spuCreated = Boolean.TRUE;
                    }
                    BizSupplyPlanProductSku productSku = new BizSupplyPlanProductSku();
                    productSku.setProductId(supplyPlanProduct.getProductId());
                    productSku.setFillBasis(BizSupplySkuFillBasisEnum.AFTER_SALE.getValue());
                    productSku.setSkuSnapshotId(NumberConstants.LONG_ZERO);
                    productSku.setSkuPdId(skuRespVo.getSkuPdId());
                    productSku.setSkuPdCode(skuRespVo.getSkuPdCode());
                    productSku.setSkuNormalQuantity(skuRespVo.getReissueQuantity());
                    productSku.setSupplierId(skuRespVo.getSupplierId());
                    productSku.setSupplierCode(skuRespVo.getSupplierCode());
                    productSku.setSupplierName(skuRespVo.getSupplierName());
                    productSku.setSupplierType(skuRespVo.getSupplierType());
                    productSku.setReplenishSpecs(productSku.getReplenishSpecs());

                    skuList.add(productSku);
                }
            }
            if (Boolean.TRUE.equals(spuCreated)) {

                // 设置库存
                List<Long> stockUpSkuIdList = skuList.stream()
                        .map(BizSupplyPlanProductSku::getSkuPdId).toList();
                List<PdInfoSku> enableSkus = pdInfoSkuService.getEnableSkuInfosByPdIds(stockUpSkuIdList);
                Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(stockUpSkuIdList);
                List<Long> enableSkuIds = enableSkus.stream().map(PdInfoSku::getSkuPdId).toList();
                skuList.forEach(s -> {
                    if (Objects.nonNull(s.getSkuPdId()) && !enableSkuIds.contains(s.getSkuPdId())) {
                        s.setSkuIsEnabled(NumberConstants.ONE);
                    }
                    s.setAvailableStock(pdInvMap.getOrDefault(s.getSkuPdId(), BigDecimal.ZERO));
                });


                supplyPlanProduct.setSkuList(skuList);
                BigDecimal pdCount = skuList.stream().map(BizSupplyPlanProductSku::getSkuNormalQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                supplyPlanProduct.setNormalQuantity(pdCount);
                supplyPlanProduct.setGiveawayQuantity(BigDecimal.ZERO);
                supplyPlanProduct.setSentGiveawayQuantity(BigDecimal.ZERO);
                supplyPlanProduct.setSentNormalQuantity(BigDecimal.ZERO);

                pdEntities.add(supplyPlanProduct);
            }
        }
        bizSupplyPlanVo.setSupplyPlanProducts(pdEntities);
        // 处理sku的回填数量数据
        bizAutoGenerationOrderService.handlerSupplySkuCount(pdEntities);

        // 生成供货计划单
        bizSupplyPlanService.generate(bizSupplyPlanVo);

        // 修改订单发货状态
        updateAfterOrderShippingStatus(id, BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode());

        return BaseResult.ofSuccess(Boolean.TRUE);
    }


    public BaseResult<Boolean> validateGenerateSaleReturn(Long id) {

        BizAfterSalesOrderDetailVo detailAndProductVo = getDetailAndProduct(id);
        BizAfterSalesOrder base = detailAndProductVo.getBase();
        // 判断订单状态
        if (base.getBillStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39406);
        }
        if (base.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CANCELLED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CLOSED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39407, BizSourceBillTypeEnum.SALES_RETURN_ORDER.getDesc());
        }

        // 产品列表
        List<BizAfterSalesOrderProductSpuRespVo> productList = detailAndProductVo.getProductList();

        // 判断单据下产品的售后类型 (必须包含能生成销售退货单的类型：)
        // 校验：必须存在【需要退货且退货数量>0】的商品
        boolean hasNeedReturn = productList.stream()
                .filter(Objects::nonNull) // 过滤掉null的SPU
                .map(BizAfterSalesOrderProductSpuRespVo::getSkuItemList) // 提取SKU列表
                .filter(Objects::nonNull) // 过滤掉null的SKU列表（防止NPE）
                .flatMap(Collection::stream) // 安全拉平流
                .filter(Objects::nonNull) // 过滤null SKU
                .anyMatch(sku -> {
                    // 获取售后类型
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(sku.getAfterSalesCode());
                    // 判断：类型有效 + 需要退货 + 退货数量>0
                    return typeEnum != null
                            && Boolean.TRUE.equals(typeEnum.isNeedReturn())
                            && sku.getReturnQuantity() != null
                            && sku.getReturnQuantity().compareTo(BigDecimal.ZERO) > 0;
                });

        // 无可退货商品，抛异常
        if (!hasNeedReturn) {
            throw new ServiceException(BusinessCenterErrorCode.E39408, base.getBillCode());
        }

        // 过滤并分组新请求中的产品，只保留有退货数量的产品
        // 遍历本单据包含的产品信息，判断每一个产品是否满足条件
        for (BizAfterSalesOrderProductSpuRespVo spuRespVo : productList) {
            if (spuRespVo.getSource() == 1) {
                List<BizAfterSalesOrderProductSkuRespVo> skuItemList = spuRespVo.getSkuItemList();
                for (BizAfterSalesOrderProductSkuRespVo skuRespVo : skuItemList) {
                    if (skuRespVo.getReturnQuantity().compareTo(skuRespVo.getOutSendNum()) > 0) {
                        throw new ServiceException(BusinessCenterErrorCode.E39409, skuRespVo.getSkuPdCode());
                    }
                }
            }
        }

        if (base.getReturnStatus() == 2 || base.getReturnStatus() == 3 || base.getReturnStatus() == 4) {
            throw new ServiceException(BusinessCenterErrorCode.E39410);
        }

        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Boolean> validateGenerateRefundApply(Long id) {

        BizAfterSalesOrderDetailVo detailAndProductVo = getDetailAndProduct(id);
        BizAfterSalesOrder base = detailAndProductVo.getBase();
        // 判断订单状态
        if (base.getBillStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39406);
        }
        if (base.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CANCELLED.getValue()) ||
                base.getBillStatus().equals(BizOrderStatusEnum.CLOSED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39407, BizSourceBillTypeEnum.REFUND_APPLY_BILL.getDesc());
        }
        // 单据为退款中或已退款，抛异常
        if (base.getRefundStatus() == 2 || base.getRefundStatus() == 4) {
            throw new ServiceException(BusinessCenterErrorCode.E39412);
        }

        // 产品列表
        List<BizAfterSalesOrderProductSpuRespVo> productList = detailAndProductVo.getProductList();

        boolean hasNeedRefund = productList.stream()
                .filter(Objects::nonNull) // 过滤掉null的SPU
                .map(BizAfterSalesOrderProductSpuRespVo::getSkuItemList) // 提取SKU列表
                .filter(Objects::nonNull) // 过滤掉null的SKU列表（防止NPE）
                .flatMap(Collection::stream) // 安全拉平流
                .filter(Objects::nonNull) // 过滤null SKU
                .anyMatch(sku -> {
                    // 获取售后类型
                    BizAfterSaleTypeEnum typeEnum = BizAfterSaleTypeEnum.getByCode(sku.getAfterSalesCode());
                    // 判断：类型有效 + 需要退货 + 退货数量>0
                    return typeEnum != null
                            && Boolean.TRUE.equals(typeEnum.isNeedRefund());
                });

        // 无产品的售后类型为退款，抛异常
        if (!hasNeedRefund) {
            throw new ServiceException(BusinessCenterErrorCode.E39411, base.getBillCode());
        }

        Long sourceBillId = base.getSourceBillId();
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(base.getSourceBillType())) {
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(sourceBillId);
            if (Objects.equals(domesticOrderBase.getReceiptStatus(), BizOrderCollectionStatusEnum.UN_COLLECTION.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.E39413);
            }
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(base.getSourceBillType())) {
            BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(sourceBillId);
            if (Objects.equals(exportOrderBase.getReceiptStatus(), BizOrderCollectionStatusEnum.UN_COLLECTION.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.E39413);
            }
        }
        // 获取已退款金额
        FmsRefundRecordPageVo fmsRefundRecordPageVo = new FmsRefundRecordPageVo();
        fmsRefundRecordPageVo.setId(null);
        fmsRefundRecordPageVo.setRelationId(sourceBillId);
        List<FmsRefundRecordRespVo> refundRecordRespVos = refundApplyBillService.listRefundRecord(fmsRefundRecordPageVo);
        if (CollUtil.isNotEmpty(refundRecordRespVos)) {
            BigDecimal refundedAmounts = refundRecordRespVos.stream().map(FmsRefundRecordRespVo::getRefundAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (refundedAmounts.compareTo(base.getSourceOrderAmount()) >= 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39414);
            }
        }
        return BaseResult.ofSuccess(true);
    }


    public BaseResult<Boolean> generateRefundApply(Long id) {

        // 查询现有的售后服务单
        // 基础信息
        BizAfterSalesOrder base = getBizAfterSalesOrderById(id);

        FmsRefundApplyBillBaseVo refundApplyBill = new FmsRefundApplyBillBaseVo();
        refundApplyBill.setCurrencyId(base.getCurrencyId());
        refundApplyBill.setCurrencyName(base.getCurrencyName());
        refundApplyBill.setSourceOrderId(base.getId());
        refundApplyBill.setSourceOrderCode(base.getBillCode());
        refundApplyBill.setSourceOrderType(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        SecurityUserInfo user = SecurityUtil.getUser();
        List<CurrUserDeptRespVo> deptList = user.getDeptList();
        if (CollUtil.isNotEmpty(deptList) && deptList.size() == 1) {
            refundApplyBill.setDeptId(deptList.get(0).getDeptId());
            refundApplyBill.setDeptName(deptList.get(0).getDeptName());
        }

        // 设置银行信息
        SysBankAccountReqVo bankAccountReqVo = new SysBankAccountReqVo();
        bankAccountReqVo.setModuleId(base.getCustomerId());
        bankAccountReqVo.setModuleName("Customer");
        BaseResult<List<SysBankAccountPageVo>> listBaseResult = sysBankAccountService.queryList(bankAccountReqVo);
        if (listBaseResult.isSuccess()) {
            List<SysBankAccountPageVo> accountList = listBaseResult.getData();
            if (CollUtil.isNotEmpty(accountList)) {
                SysBankAccountPageVo defaultAccount = accountList.stream()
                        .filter(item -> Integer.valueOf(0).equals(item.getIsDefault()))
                        .findFirst()
                        // 没找到默认账户，且列表有数据则取第一条
                        .orElse(accountList.isEmpty() ? null : accountList.get(0));
                if (defaultAccount != null) {
                    // 这里替换成你实际的表单对象，比如 infoForm
                    refundApplyBill.setAccountName(defaultAccount.getAccountName());
                    refundApplyBill.setBankAccount(defaultAccount.getBankAccount());
                    refundApplyBill.setBankOfDeposit(defaultAccount.getBankOfDeposit());
                }
            }
        }

        // 关联订单集合
        FmsApplyBillRelationOrder relationOrder = new FmsApplyBillRelationOrder();
        relationOrder.setRelationId(base.getSourceBillId());
        relationOrder.setRelationCode(base.getSourceBillCode());
        relationOrder.setRelationBillType(base.getSourceBillType());
        relationOrder.setRelationById(base.getSourceCreateBy());
        relationOrder.setRelationBy(base.getSourceCreateName());
        relationOrder.setRelationCurrency(base.getCurrencyName());
        relationOrder.setRelationCustomerId(base.getCustomerId());
        relationOrder.setOriginalCustomerId(base.getOriginalCustomerId());
        relationOrder.setRelationAmount(base.getSourceOrderAmount());
        relationOrder.setReceivedAmount(base.getSourceReceivedAmount());
        refundApplyBill.setAddRelationOrders(Collections.singletonList(relationOrder));

        // 生成销售退货单
        fmsRefundApplyBillService.generate(refundApplyBill);

        // 修改订单发货状态
        updateAfterOrderRefundStatus(id, BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 更新 售后服务单 收款状态
     *
     * @param transmissionVos
     * @param statTimeCollections
     * @param receiptStateMap
     */
    public void updateReceiptStatus(List<OrderPriceTransmissionVo> transmissionVos,
                                    List<StatTimeOrderCollection> statTimeCollections,
                                    Map<Long, Integer> receiptStateMap) {

        log.info("售后服务单==》收款状态，参数信息{}", JSON.toJSONString(transmissionVos));
        List<Long> orderIds = transmissionVos.stream()
                .map(OrderPriceTransmissionVo::getId).toList();

        // 查询对应的基础信息
        List<BizAfterSalesOrder> bizAfterSalesOrders = baseMapper.selectByIds(orderIds);

        if (CollUtil.isNotEmpty(bizAfterSalesOrders)
                && NumberUtil.equals(bizAfterSalesOrders.size(), orderIds.size())) {

            SecurityUserInfo user = SecurityUtil.getUser();

            // 本次收款金额
            Map<Long, BigDecimal> baseParamMap = transmissionVos.stream()
                    .collect(Collectors.toMap(OrderPriceTransmissionVo::getId, OrderPriceTransmissionVo::getPrice));
            BigDecimal range = sysParamSettingService.getBigDecimalValue(
                    SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, user.getOrgId());
            for (BizAfterSalesOrder bizAfterSalesOrder : bizAfterSalesOrders) {
                // 本次 收款金额
                BigDecimal price = baseParamMap.getOrDefault(bizAfterSalesOrder.getId(), BigDecimal.ZERO);
                // 总收款金额（历史收款金额 + 本次收款金额）
                BigDecimal receiptAmount = bizAfterSalesOrder.getReceiptAmount() == null
                        ? price : bizAfterSalesOrder.getReceiptAmount().add(price);
                bizAfterSalesOrder.setReceiptAmount(receiptAmount);

                BigDecimal totalWait = Optional.ofNullable(bizAfterSalesOrder.getTotalWaitReceiveAmount())
                        .orElse(BigDecimal.ZERO);

                if (NumberUtil.isGreaterOrEqual(receiptAmount, totalWait.multiply(range))) {
                    bizAfterSalesOrder.setReceiptStatus(BizReceiptStatusEnum.RECEIPTED.getValue());
                } else {
                    bizAfterSalesOrder.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
                }
                receiptStateMap.put(bizAfterSalesOrder.getId(), bizAfterSalesOrder.getReceiptStatus());
            }
            selfService.updateReceiptInfos(bizAfterSalesOrders);
        }

        // 新增实时收款信息表
        transOrderCollection(statTimeCollections, bizAfterSalesOrders);
        statTimeOrderCollectionService.insertBatch(statTimeCollections);
    }

    public void updateReceiptInfos(List<BizAfterSalesOrder> bizAfterSalesOrders) {
        baseMapper.updateReceiptInfos(bizAfterSalesOrders);
    }

    private void transOrderCollection(List<StatTimeOrderCollection> statTimeOrderCollections,
                                      List<BizAfterSalesOrder> afterSalesOrders) {
        Map<Long, BizAfterSalesOrder> baseMap = afterSalesOrders.stream()
                .collect(Collectors.toMap(BizAfterSalesOrder::getId, Function.identity()));

        // 根据销售订单类型获取对应的部门名称
        Map<Long, Long> deptIdMap = new HashMap<>();
        Map<Long, String> deptNameMap = new HashMap<>();
        List<Long> domesticOrderIds = afterSalesOrders.stream()
                .filter(item -> item.getSourceBillType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                .map(BizAfterSalesOrder::getSourceBillId).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(domesticOrderIds)) {
            List<BizDomesticOrderBase> bizDomesticOrderBases = domesticOrderBaseService.getBaseMapper().selectByIds(domesticOrderIds);
            if (CollUtil.isNotEmpty(bizDomesticOrderBases)) {
                for (BizDomesticOrderBase orderBase : bizDomesticOrderBases) {
                    deptIdMap.put(orderBase.getOrderId(), orderBase.getSaleDepartmentId());
                    deptNameMap.put(orderBase.getOrderId(), orderBase.getSaleDepartment());
                }
            }
        }
        List<Long> exportOrderIds = afterSalesOrders.stream()
                .filter(item -> item.getSourceBillType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .map(BizAfterSalesOrder::getSourceBillId).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(exportOrderIds)) {
            List<BizExportOrderBase> bizExportOrderBases = exportOrderBaseService.getBaseMapper().selectByIds(exportOrderIds);
            if (CollUtil.isNotEmpty(bizExportOrderBases)) {
                for (BizExportOrderBase orderBase : bizExportOrderBases) {
                    deptIdMap.put(orderBase.getId(), orderBase.getDeptId());
                    deptNameMap.put(orderBase.getId(), orderBase.getDeptName());
                }
            }
        }

        for (StatTimeOrderCollection statTimeOrderCollection : statTimeOrderCollections) {
            BizAfterSalesOrder orderBase = baseMap.get(statTimeOrderCollection.getSaleOrderId());
            statTimeOrderCollection.setDeptId(deptIdMap.get(orderBase.getSourceBillId()));
            statTimeOrderCollection.setDeptName(deptNameMap.get(orderBase.getSourceBillId()));
            statTimeOrderCollection.setSaleType(orderBase.getSaleType());
        }
    }

    public List<AfterSalesProductForSaleOrderRespVo> getAfterSalesOrderProductsByOrderIds(List<Long> afterSalesOrderIds) {
        return bizAfterSalesOrderProductSpuService.getProductsByOrderIds(afterSalesOrderIds);
    }
}
