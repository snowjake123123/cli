package com.huake.erp.business.service;

import com.huake.erp.crm.service.CrmCustomerBaseService;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.controller.BizSaleOrderCommonService;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.OrderPriceTransmissionVo;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.util.InventoryCalculatorUtil;
import com.huake.erp.crm.service.BizCommonService;
import com.huake.erp.crm.service.CustomerBaseOrderService;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysContractService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出口订单流程 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
@Slf4j
public class BizExportOrderProcessService extends ServiceImpl<BizExportOrderBaseMapper, BizExportOrderBase> {

    @Resource
    private SysContractService sysContractService;
    @Resource
    private BizExportOrderProductService bizExportOrderProductService;
    @Resource
    private BizExportOrderTradeService bizExportOrderTradeService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;
    @Resource
    private BizSaleOrderCommonService bizSaleOrderCommonService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private CustomerBaseOrderService customerBaseOrderService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;


    /**
     * 出口订单-发起流程提交
     *
     * @param orderUpsertVo 出口订单-发起流程提交
     * @return 是否发起成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#orderUpsertVo.base.id")
    @InqAggregateWrite(bills = "#p0.base.id", adoptions = "#p0.inquiryQuotationVos", billType = BizSourceBillTypeEnum.EXPORT_ORDER)
    public BaseResult<? extends Object> approval(BizExportOrderUpsertVo orderUpsertVo) {
        // 判断订单状态
        BizExportOrderBase orderBase = orderUpsertVo.getBase();

        // 校验产品是否下架
        BaseResult<IResultCode> baseErrorCodeBaseResult = checkProductStatus(orderUpsertVo);
        if (!baseErrorCodeBaseResult.isSuccess()) {
            return baseErrorCodeBaseResult;
        }

        // 校验客户私海权限
        IResultCode resultCode = checkCustomerPermission(orderUpsertVo);
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }

        //判断修改还是新增
        BaseResult<String> result;

        // 发起审核即填充提交时间
        orderBase.setSubmitDate(new Date());
        orderBase.setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(orderBase.getCurrencyName()));

        if (BizCommonCheckUtils.isNewOrder(orderBase.getId())) {
            result = bizExportOrderBaseService.insert(orderUpsertVo, Collections.emptyList());
        } else {
            result = bizExportOrderBaseService.edit(orderUpsertVo);
        }
        if (!result.isSuccess()) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return result;
        }

        // 更新状态
        LambdaUpdateWrapper<BizExportOrderBase> updateWrapper = new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                .eq(BizExportOrderBase::getId, orderBase.getId());
        bizExportOrderBaseService.update(updateWrapper);

        // 发起流程
        processOperation.createProcess(getPcsSubmitParam(orderBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::pass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizExportOrderBase::getFlowState)
                .start();
        crmCustomerBaseService.updateExportOrderTransactionStatus(orderBase.getCustomerId(), orderBase.getId());

        return BaseResult.ofSuccess();
    }


    /**
     * 出口订单审批同意
     *
     * @param formId 口订单id
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#formId")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult pass(Long formId) {
        bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizExportOrderBase::getId, formId));
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), formId, false);
        return PcsBizEventResult.success();
    }

    /**
     * 提交
     *
     * @param orderUpsertVo 订单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#orderUpsertVo.base.id")
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#orderUpsertVo.base.id")
    @InqAggregateWrite(bills = "#p0.base.id", adoptions = "#p0.inquiryQuotationVos", billType = BizSourceBillTypeEnum.EXPORT_ORDER)
    public BaseResult<?> submit(BizExportOrderUpsertVo orderUpsertVo) {
        // 校验产品是否下架
        BaseResult<IResultCode> baseErrorCodeBaseResult = checkProductStatus(orderUpsertVo);
        if (!baseErrorCodeBaseResult.isSuccess()) {
            return baseErrorCodeBaseResult;
        }

        IResultCode resultCode = checkCustomerPermission(orderUpsertVo);
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        erpService.performBusinessLogic(orderUpsertVo);
        // 提交业务完成后复查完成条件，避免无需收款订单因没有后续收款回写而停留在执行中。
        bizExportOrderBaseService.updateStatus(orderUpsertVo.getBase().getId());
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), orderUpsertVo.getBase().getId(), true);
        return BaseResult.ofSuccess(orderUpsertVo.getBase().getId());
    }

    /**
     * 取消提交
     *
     * @param id 主键id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelApproval(Long id) {
        if (Objects.isNull(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ID_NOT_EXIST);
        }
        BizExportOrderBase orderBase = bizExportOrderBaseService.checkAndGetOrder(id);

        if (!Objects.equals(orderBase.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                && !Objects.equals(orderBase.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        if (PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowState())) {
            processOperation.backEnd(id);
            BaseResult<Object> cancel = processOperation.disable(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        } else {
            BaseResult<Object> cancel = processOperation.cancel(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        }

        bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(BizExportOrderBase::getId, id));

        bizExportOrderBaseService.clearSubmitDate(id);

        // 判断是否需要更新客户的成交状态为未成交
        bizSaleOrderCommonService.updateCustomerDealStatus(orderBase.getCustomerId(),
                BizSourceBillTypeEnum.EXPORT_ORDER, orderBase.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 审核驳回调用解冻方法
     *
     * @param id 主键id
     * @return 驳回是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long id) {
        BizExportOrderBase orderBase = bizExportOrderBaseService.checkAndGetOrder(id);

        // 更改出口订单状态 审核驳回
        bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .eq(BizExportOrderBase::getId, id));

        //清除提交时间
        bizExportOrderBaseService.clearSubmitDate(id);

        if (PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowState()) && orderBase.getSubmitDate() != null) {
            bizSaleOrderCommonService.updateCustomerDealStatus(orderBase.getCustomerId(),
                    BizSourceBillTypeEnum.EXPORT_ORDER, orderBase.getId());
        }
        return PcsBizEventResult.success();
    }


    /**
     * 审核通过之后流程调整
     *
     * @param id 出口订单id
     * @return 是否审核通过
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long id) {
        log.info("出口订单==》审核通过之后回调方法:{}", id);
        BizExportOrderBase bizExportOrderBase = bizExportOrderBaseService.getById(id);
        if (Objects.isNull(bizExportOrderBase)) {
            log.info("出口订单==》无出口订单信息{}", id);
            return PcsBizEventResult.success();
        }

        // 获取产品信息
        List<BizExportOrderProduct> products = bizExportOrderProductService.getProductDetailListByOrderId(id);
        if (CollUtil.isEmpty(products)) {
            log.info("出口订单==》无出口订单产品信息{}", id);
            return PcsBizEventResult.success();
        }

        // 入库状态
        Integer warehousingStatus = null;

        // 交货日期
        Date deliveryDate = getDeliveryDate(bizExportOrderBase.getId());

        // 已有入库数量
        if (products.stream()
                .anyMatch(product -> BizPdStockUpEnum.warehousingStockUp().contains(product.getStockUp()))) {

            // 入库状态设置
            warehousingStatus = WmsEntryStatusEnum.PART_ENTRY.getEntryStatus();
            // 判断所有商品是否是库存商品
            if (products.stream().allMatch(product ->
                    Objects.equals(product.getStockUp(), BizPdStockUpEnum.REPERTORY.getStockUp()))) {
                warehousingStatus = WmsEntryStatusEnum.IS_ENTRY.getEntryStatus();
            }
            // 设置入库数量
            List<BizExportOrderProduct> updateExportProducts = products.stream()
                    .filter(product -> BizPdStockUpEnum.warehousingStockUp().contains(product.getStockUp()))
                    .toList();
            for (BizExportOrderProduct updateExportProduct : updateExportProducts) {
                updateExportProduct.setReceiptQuantity(updateExportProduct.getQuantity());
                if (BizPdStockUpEnum.partialStockUp().contains(updateExportProduct.getStockUp())) {
                    updateExportProduct.setReceiptQuantity(updateExportProduct.getInventoryQuantity());
                }
            }
            if (CollUtil.isNotEmpty(updateExportProducts)) {
                bizExportOrderProductService.updateBatchById(updateExportProducts);
            }
        }

        // 更新订单信息
        updateExportOrderStatus(warehousingStatus, deliveryDate, bizExportOrderBase.getId());

        return PcsBizEventResult.success();
    }

    /**
     * 更新出口订单信息
     *
     * @param warehousingStatus 入库状态
     * @param deliveryDate      交货日期
     * @param id                出口订单主键id
     */
    private void updateExportOrderStatus(Integer warehousingStatus, Date deliveryDate, Long id) {
        // 判断是否更新出口订单信息
        if (Objects.nonNull(warehousingStatus) || Objects.nonNull(deliveryDate)) {
            LambdaUpdateWrapper<BizExportOrderBase> eq = new LambdaUpdateWrapper<BizExportOrderBase>()
                    .eq(BizExportOrderBase::getId, id);
            if (Objects.nonNull(deliveryDate)) {
                eq.set(BizExportOrderBase::getDeliveryDate, deliveryDate);
            }
            if (Objects.nonNull(warehousingStatus)) {
                eq.set(BizExportOrderBase::getWarehousingStatus, warehousingStatus);
            }
            bizExportOrderBaseService.update(eq);
        }
    }

    /**
     * 获取交货日期 收款条件 0：指定日期为交货日期
     *
     * @param id 出口订单id
     * @return 获取交货日期
     */
    private Date getDeliveryDate(Long id) {
        BizExportOrderTrade exportOrderTrade = bizExportOrderTradeService.getTradeByExportOrdId(id);
        if (Objects.isNull(exportOrderTrade)) {
            return null;
        }

        Date deliveryDate = Optional.of(exportOrderTrade)
                .map(BizExportOrderTrade::getDeliveryDate)
                .orElse(null);
        if (Objects.nonNull(deliveryDate)
                && Objects.equals(exportOrderTrade.getDeliveryDateType(), NumberConstants.ZERO)) {
            return deliveryDate;
        }
        return null;
    }

    /**
     * 获取交货日期
     *
     * @param orderBase       出口订单更新数据
     * @param exportOrderBase 出口订单原始信息
     */
    private void getDeliveryDate(BizExportOrderBase orderBase, BizExportOrderBase exportOrderBase) {
        // 已经有了交货日期的,无需调整
        if (Objects.nonNull(exportOrderBase.getDeliveryDate())) {
            return;
        }

        // 无出口订单财务信息,不进行数据判断
        BizExportOrderTrade exportOrderTrade =
                bizExportOrderTradeService.getTradeByExportOrdId(exportOrderBase.getId());
        if (Objects.isNull(exportOrderTrade)) {
            return;
        }

        BigDecimal receiptAmount = Objects.isNull(exportOrderBase.getReceiptAmount())
                ? BigDecimal.ZERO : exportOrderBase.getReceiptAmount();

        int days = Optional.of(exportOrderTrade).map(BizExportOrderTrade::getDay)
                .orElse(NumberConstants.ZERO);

        Date deliveryDate = DateUtils.addDays(new Date(), days);
        boolean advancePayment = exportOrderTrade.getDeliveryDateType() == NumberConstants.ONE
                && NumberUtil.equals(receiptAmount, BigDecimal.ZERO);
        boolean fullPayment = Objects.equals(orderBase.getReceiptStatus(),
                BizOrderCollectionStatusEnum.ALL_COLLECTION.getValue());
        // 预付款 || 尾款
        if (advancePayment || fullPayment) {
            orderBase.setDeliveryDate(deliveryDate);
        }
    }

    /**
     * 采购订单入库
     *
     * @param transmission 回填的数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourcePurchaseReceiptOrder(OrderQuantityTransmissionVo transmission) {
        log.info("出口订单==》由采购订单入库,传递的参数：{}", JSON.toJSONString(transmission));
        receiptOrder(transmission);
    }

    /**
     * 生产任务单入库
     *
     * @param transmission 回填的数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceProductionReceiptOrder(OrderQuantityTransmissionVo transmission) {
        log.info("出口订单==》由生产任务单入库,传递的参数：{}", JSON.toJSONString(transmission));
        receiptOrder(transmission);
    }

    /**
     * 出运计划单触发出口订单出运
     *
     * @param transmission 回填的数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceLogisticsShippingOrder(OrderQuantityTransmissionVo transmission) {
        log.info("出口订单==》出运计划单触发出口订单出运,参数：{}", JSON.toJSONString(transmission));
        Long id = transmission.getId();
        List<OrderQuantityTransmissionVo.PdNum> pdNumList = transmission.getPdNums();
        BizExportOrderBase orderBase = bizExportOrderBaseService.getById(id);
        List<BizExportOrderProductDetailRespVo> products = bizExportOrderProductService.getProductByExportOrdIdWithPdImg(id);

        // 累计各产品的出库数量（标品 / 赠品）
        Map<Long, BigDecimal> normalQuantityMap = InventoryCalculatorUtil.accumulateQuantityMap(pdNumList, true);
        Map<Long, BigDecimal> giveawayQuantityMap = InventoryCalculatorUtil.accumulateQuantityMap(pdNumList, false);

        if (keepOn(transmission, orderBase, products, normalQuantityMap)) {
            return;
        }

        // 累加出库数量并收集待更新的产品
        // 同pdId多行（拆单场景）时本批出库量按行剩余应出量分摊，避免每行都累加整批数量造成复计
        Map<Long, BigDecimal> remainingNormalMap = new HashMap<>(normalQuantityMap);
        Map<Long, BigDecimal> remainingGiveawayMap = new HashMap<>(giveawayQuantityMap);
        List<BizExportOrderProduct> updateBatch = Lists.newArrayList();
        for (BizExportOrderProductDetailRespVo product : products) {
            BigDecimal addNormal = normalQuantityMap.get(product.getPdId());
            BigDecimal addGiveaway = giveawayQuantityMap.get(product.getPdId());
            if (addNormal == null && addGiveaway == null) {
                // 未出运的产品跳过
                continue;
            }
            if (addNormal != null) {
                BigDecimal alreadyOut = Objects.isNull(product.getNormalOutboundQuantity())
                        ? BigDecimal.ZERO : product.getNormalOutboundQuantity();
                BigDecimal cap = product.getQuantity().subtract(alreadyOut).max(BigDecimal.ZERO);
                BigDecimal addCount = remainingNormalMap.get(product.getPdId()).min(cap);
                remainingNormalMap.put(product.getPdId(), remainingNormalMap.get(product.getPdId()).subtract(addCount));
                product.setNormalOutboundQuantity(alreadyOut.add(addCount));
            }
            if (addGiveaway != null) {
                BigDecimal alreadyOut = Objects.isNull(product.getGiveawayOutboundQuantity())
                        ? BigDecimal.ZERO : product.getGiveawayOutboundQuantity();
                BigDecimal giveawayCount = Objects.isNull(product.getGiveawayCount())
                        ? BigDecimal.ZERO : product.getGiveawayCount();
                BigDecimal cap = giveawayCount.subtract(alreadyOut).max(BigDecimal.ZERO);
                BigDecimal addCount = remainingGiveawayMap.get(product.getPdId()).min(cap);
                remainingGiveawayMap.put(product.getPdId(),
                        remainingGiveawayMap.get(product.getPdId()).subtract(addCount));
                product.setGiveawayOutboundQuantity(alreadyOut.add(addCount));
            }
            updateBatch.add(product);
        }

        // 更新产品出库数量信息
        bizExportOrderProductService.updateBatchById(updateBatch);

        // 更新出口订单单据状态
        Integer shipmentStatus = wmsInvoiceQueryService.fullShipment(id);
        bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getShipmentStatus, shipmentStatus)
                .eq(BizExportOrderBase::getId, id));

        // 更新销售订单状态
        if (Objects.equals(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus(), shipmentStatus)) {
            bizExportOrderBaseService.updateStatus(id);
        }
    }

    /**
     * 只重算出口订单出运状态，不调整产品出库数量。
     *
     * <p>调用方在销售来源锁内完成数量回写或冲销后调用，只重算状态，不重复累计数量。</p>
     *
     * @param id 出口订单id
     */
    public void refreshShipmentStatus(Long id) {
        log.info("出口订单==》混合出运计划直发部分出库触发重算出运状态，订单id：{}", id);
        if (Objects.isNull(bizExportOrderBaseService.getById(id))) {
            return;
        }
        // 取得销售订单锁后，按最新出运计划单状态重算；冲销后允许状态回退，只更新状态字段。
        Integer shipmentStatus = wmsInvoiceQueryService.fullShipment(id);
        bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getShipmentStatus, shipmentStatus)
                .eq(BizExportOrderBase::getId, id));
        if (Objects.equals(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus(), shipmentStatus)) {
            bizExportOrderBaseService.updateStatus(id);
        }
    }

    /**
     * 更新出口订单收款状态
     *
     * <p>应收金额为0时直接置无需收款，避免收款金额0大于等于阈值0×系数被误判为已收款。</p>
     *
     * @param exportOrderBase 出口订单
     */
    public void setReceiptStatus(BizExportOrderBase exportOrderBase) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BigDecimal value = sysParamSettingService.getBigDecimalValue(
                SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, user.getOrgId());

        // 收款金额
        BigDecimal receiptAmount = exportOrderBase.getReceiptAmount() == null
                ? BigDecimal.ZERO : exportOrderBase.getReceiptAmount();
        if (Objects.nonNull(exportOrderBase.getTotalOrderAmount())
                && NumberUtil.isLessOrEqual(exportOrderBase.getTotalOrderAmount(), BigDecimal.ZERO)) {
            exportOrderBase.setReceiptStatus(BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue());
        } else if (NumberUtil.isGreaterOrEqual(receiptAmount, exportOrderBase.getTotalOrderAmount().multiply(value))) {
            exportOrderBase.setReceiptStatus(BizReceiptStatusEnum.RECEIPTED.getValue());
        } else if (NumberUtil.equals(receiptAmount, BigDecimal.ZERO)) {
            exportOrderBase.setReceiptStatus(BizReceiptStatusEnum.UN_RECEIPT.getValue());
        } else {
            exportOrderBase.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
        }
        // 需要修改对应的生产任务单的收款状态
        productionOrderBaseService.updateReceiptStatus(exportOrderBase.getId(), exportOrderBase.getReceiptStatus());

    }

    /**
     * 保存或修改时按无需收款口径刷新收款状态：应收金额为0置无需收款；金额回到正数且此前为无需收款时回退未收款。
     *
     * @param orderBase            待落库的订单信息
     * @param currentReceiptStatus 库中当前收款状态，新增时为null
     */
    public void applyNeedNotReceiptStatus(BizExportOrderBase orderBase, Integer currentReceiptStatus) {
        if (Objects.nonNull(orderBase.getTotalOrderAmount())
                && NumberUtil.isLessOrEqual(orderBase.getTotalOrderAmount(), BigDecimal.ZERO)) {
            orderBase.setReceiptStatus(BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue());
        } else if (Objects.equals(currentReceiptStatus, BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue())) {
            orderBase.setReceiptStatus(BizReceiptStatusEnum.UN_RECEIPT.getValue());
        }
    }

    /**
     * 收款金额
     *
     * @param orderPriceTransmissions 入参
     * @param updateSaleOrderStatus
     */
    public void receiptStatus(List<OrderPriceTransmissionVo> orderPriceTransmissions,
                              List<StatTimeOrderCollection> statTimeOrderCollections,
                              Map<Long, Integer> receiptStateMap, boolean updateSaleOrderStatus) {
        log.info("出口订单==》收款状态,参数信息{}", JSON.toJSONString(orderPriceTransmissions));

        List<Long> orderIds = orderPriceTransmissions.stream()
                .map(OrderPriceTransmissionVo::getId).toList();

        List<BizExportOrderBase> exportOrderBases = bizExportOrderBaseService.listByIds(orderIds);
        if (CollUtil.isEmpty(exportOrderBases)
                || !NumberUtil.equals(orderPriceTransmissions.size(), exportOrderBases.size())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_NO_FOUND);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> updateStatusIds = Lists.newArrayList();
        List<BizExportOrderBase> updateBatch = Lists.newArrayList();
        Map<Long, BigDecimal> baseParamMap = orderPriceTransmissions.stream()
                .collect(Collectors.toMap(OrderPriceTransmissionVo::getId, OrderPriceTransmissionVo::getPrice));

        // 收款认领单 订单金额与收款累计和的误差下限参数
        BigDecimal value = sysParamSettingService.getBigDecimalValue(
                SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, user.getOrgId());
        for (BizExportOrderBase exportOrderBase : exportOrderBases) {

            BigDecimal price = baseParamMap.getOrDefault(exportOrderBase.getId(), BigDecimal.ZERO);

            BigDecimal receiptAmount = Objects.isNull(exportOrderBase.getReceiptAmount())
                    ? BigDecimal.ZERO : exportOrderBase.getReceiptAmount();
            // 收款金额
            receiptAmount = receiptAmount.add(price);

            BizExportOrderBase orderBase = new BizExportOrderBase();
            orderBase.setId(exportOrderBase.getId());
            orderBase.setReceiptAmount(receiptAmount);
            orderBase.setReceiptStatus(WmsEntryStatusEnum.PART_ENTRY.getEntryStatus());
            if (NumberUtil.isGreaterOrEqual(receiptAmount, exportOrderBase.getTotalOrderAmount().multiply(value))) {
                updateStatusIds.add(exportOrderBase.getId());
                orderBase.setReceiptStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
            }
            getDeliveryDate(orderBase, exportOrderBase);
            updateBatch.add(orderBase);
            receiptStateMap.put(orderBase.getId(), orderBase.getReceiptStatus());
            //需要修改对应的生产任务单的收款状态
            productionOrderBaseService.updateReceiptStatus(orderBase.getId(), orderBase.getReceiptStatus());
        }

        // 更新订单收款状态
        bizExportOrderBaseService.updateReceiptInfos(updateBatch);
        if (updateSaleOrderStatus) {
            // 已收款
            for (Long updateStatusId : updateStatusIds) {
                // 更改订单状态
                bizExportOrderBaseService.updateStatus(updateStatusId);
            }

        }

        // 新增实时收款信息表
        transOrderCollection(statTimeOrderCollections, exportOrderBases);
        statTimeOrderCollectionService.insertBatch(statTimeOrderCollections);
    }

    /**
     * 组装数据
     *
     * @param statTimeOrderCollections 收款认领单信息
     * @param exportOrderBases         销售订单信息
     */
    private void transOrderCollection(List<StatTimeOrderCollection> statTimeOrderCollections,
                                      List<BizExportOrderBase> exportOrderBases) {
        Map<Long, BizExportOrderBase> baseMap =
                exportOrderBases.stream().collect(Collectors.toMap(BizExportOrderBase::getId, Function.identity()));
        for (StatTimeOrderCollection statTimeOrderCollection : statTimeOrderCollections) {
            BizExportOrderBase orderBase = baseMap.get(statTimeOrderCollection.getSaleOrderId());
            statTimeOrderCollection.setDeptId(orderBase.getDeptId());
            statTimeOrderCollection.setDeptName(orderBase.getDeptName());
            statTimeOrderCollection.setSaleType(orderBase.getSaleType());
            if (Objects.isNull(statTimeOrderCollection.getOriginalCustomerId())) {
                statTimeOrderCollection.setOriginalCustomerId(orderBase.getOriginalCustomerId());
            }
        }
    }

    /**
     * 接收入库状态
     *
     * @param transmission 回填的数据
     */
    private void receiptOrder(OrderQuantityTransmissionVo transmission) {
        Long id = transmission.getId();
        List<OrderQuantityTransmissionVo.PdNum> pdNumList = transmission.getPdNums();
        BizExportOrderBase orderBase = bizExportOrderBaseService.checkAndGetOrder(id);
        List<BizExportOrderProductDetailRespVo> products = bizExportOrderProductService.getProductByExportOrdIdWithPdImg(id);
        // 库存不做对比
        products = products.stream()
                .filter(pro -> !Objects.equals(pro.getStockUp(), BizPdStockUpEnum.REPERTORY.getStockUp()))
                .toList();

        Map<Long, BigDecimal> pdMap = InventoryCalculatorUtil.accumulateQuantityMap(pdNumList, true);
        // 销售入库数量包含采购赠品，补齐库存+采购的备货缺口（TX-197）
        InventoryCalculatorUtil.accumulateQuantityMap(pdNumList, false)
                .forEach((pdId, giveawayCount) -> pdMap.merge(pdId, giveawayCount, BigDecimal::add));

        if (keepOn(transmission, orderBase, products, pdMap)) {
            return;
        }

        // 不合格数量
        int unqualifiedQuantity = 0;
        // 同pdId多行（拆单场景）时本批入库量按行剩余应入量分摊，避免每行都累加整批数量造成复计
        Map<Long, BigDecimal> remainingMap = new HashMap<>(pdMap);
        // 判断是否存在
        List<BizExportOrderProduct> updateBatch = Lists.newArrayList();
        for (BizExportOrderProduct product : products) {
            BigDecimal totalProduct = computeTotalProduct(product);
            // 没有查询到对应的产品信息 忽略数据
            if (!pdMap.containsKey(product.getPdId())) {
                unqualifiedQuantity += compareUnqualifiedQuantity(product.getReceiptQuantity(), totalProduct);
                continue;
            }

            // 入库数量
            BigDecimal receiptQuantity = Objects.isNull(product.getReceiptQuantity())
                    ? BigDecimal.ZERO : product.getReceiptQuantity();

            BigDecimal remaining = remainingMap.get(product.getPdId());
            BigDecimal addCount = remaining.min(totalProduct.subtract(receiptQuantity).max(BigDecimal.ZERO));
            remainingMap.put(product.getPdId(), remaining.subtract(addCount));
            product.setReceiptQuantity(receiptQuantity.add(addCount));
            updateBatch.add(product);
            unqualifiedQuantity += compareUnqualifiedQuantity(product.getReceiptQuantity(), totalProduct);
        }

        // 更新产品入库数量信息
        bizExportOrderProductService.updateBatchById(updateBatch);

        // 更新出口订单单据状态
        Integer entryStatus = unqualifiedQuantity > 0 ? WmsEntryStatusEnum.PART_ENTRY.getEntryStatus()
                : WmsEntryStatusEnum.IS_ENTRY.getEntryStatus();
        bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getWarehousingStatus, entryStatus)
                .eq(BizExportOrderBase::getId, id));

        // 更新销售订单状态
        if (Objects.equals(unqualifiedQuantity, NumberConstants.INTEGER_ZERO)) {
            bizExportOrderBaseService.updateStatus(id);
        }
    }

    /**
     * 判断产品不合格数量
     *
     * @param qualifiedQuantity 合格数量
     * @param quantity          订单数量
     * @return 此产品是否合格
     */
    private int compareUnqualifiedQuantity(BigDecimal qualifiedQuantity, BigDecimal quantity) {
        if (qualifiedQuantity.compareTo(quantity) < 0) {
            return 1;
        }
        return 0;
    }

    /**
     * 判断是否可以继续执行
     *
     * @param transmission 入库参数
     * @param orderBase    订单信息
     * @param products     订单产品信息
     * @param pdMap        入库产品信息
     * @return 是否可以继续执行 true 不能进行 false 可以进行
     */
    private boolean keepOn(OrderQuantityTransmissionVo transmission,
                           BizExportOrderBase orderBase, List<BizExportOrderProductDetailRespVo> products,
                           Map<Long, BigDecimal> pdMap) {
        if (Objects.isNull(orderBase)) {
            log.info("出口订单==》入库/出库没有查询到出口订单,结束,id：{}", transmission.getId());
            return true;
        }
        List<OrderQuantityTransmissionVo.PdNum> pdNumList = transmission.getPdNums();
        if (CollUtil.isEmpty(pdNumList)) {
            log.info("出口订单==》入库/出库的产品数量为空,结束, 参数：{}", JSON.toJSONString(pdNumList));
            return true;
        }

        if (products.stream().noneMatch(o -> pdMap.containsKey(o.getPdId()))) {
            log.info("出口订单==》入库/出库：销售订单和入库产品无任何管理,结束,出口订单产品信息：{},入库产品信息：{}",
                    JSON.toJSONString(products), JSON.toJSONString(pdNumList));
            return true;
        }
        return false;
    }

    /**
     * 获取产品总数
     * 订单数量 + 赠品数量
     *
     * @param product 销售订单产品信息
     * @return 产品总数
     */
    private BigDecimal computeTotalProduct(BizExportOrderProduct product) {
        // 订单数量
        BigDecimal quantity = Objects.isNull(product.getQuantity()) ? BigDecimal.ZERO : product.getQuantity();
        // 赠品数量
        BigDecimal giveawayCount = Objects.isNull(product.getGiveawayCount()) ? BigDecimal.ZERO : product.getGiveawayCount();
        return quantity.add(giveawayCount);
    }

    /**
     * 获取提交参数
     *
     * @param orderBase 出口订单信息
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(BizExportOrderBase orderBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(orderBase.getInstanceId());
        p.setFormId(orderBase.getId());
        p.setFormCode(orderBase.getCode());
        p.setPreparedBy(orderBase.getPreparedBy());
        p.setPreparedName(orderBase.getPreparedName());
        p.setDeptId(orderBase.getDeptId());
        p.setDeptName(orderBase.getDeptName());
        p.setBillDate(orderBase.getDocumentDate());
        p.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        p.setBizFormData(orderBase);
        return p;
    }

    /**
     * 校验产品状态
     *
     * @param orderUpsertVo 出口订单信息
     * @return 错误信息
     */
    private BaseResult<IResultCode> checkProductStatus(BizExportOrderUpsertVo orderUpsertVo) {
        List<BizExportOrderProduct> productList = orderUpsertVo.getProducts();
        if (CollUtil.isEmpty(productList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        List<Long> pdIdList = productList
                .stream().map(BizExportOrderProduct::getPdId).toList();
        return bizCommonService.checkPdSpu(pdIdList);
    }

    public void setEntryStatusAndShipmentShatus(BizExportOrderBase orderBase, List<BizExportOrderProduct> products) {
        // 1. 空值校验：产品列表为空，默认设置为未入库
        if (CollUtil.isEmpty(products)) {
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
            orderBase.setShipmentStatus(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
            return;
        }

        // 2. 初始化统计变量
        // 订单总数量
        BigDecimal totalOrderCount = BigDecimal.ZERO;
        // 入库总数量
        BigDecimal totalReceiptCount = BigDecimal.ZERO;

        // 3. 遍历产品，累加订单数量和入库数量
        for (BizExportOrderProduct product : products) {
            // 空值保护：避免空指针
            BigDecimal quantity = product.getQuantity() == null ? BigDecimal.ZERO : product.getQuantity();
            BigDecimal giveawayCount = product.getGiveawayCount() == null ? BigDecimal.ZERO : product.getGiveawayCount();
            BigDecimal receiptCount = product.getReceiptQuantity() == null ? BigDecimal.ZERO : product.getReceiptQuantity();
            totalOrderCount = totalOrderCount.add(AmountUtil.add(quantity, giveawayCount));
            totalReceiptCount = totalReceiptCount.add(receiptCount);
        }

        // 4. 核心逻辑：判断入库状态
        if (totalOrderCount.compareTo(BigDecimal.ZERO) == 0 || totalReceiptCount.compareTo(BigDecimal.ZERO) == 0) {
            // 订单总数量为0、入库总数量为0，未入库
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
        } else if (totalReceiptCount.compareTo(totalOrderCount) >= 0) {
            // 入库数量 >= 订单数量，已入库
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
        } else {
            // 入库数量 >0 且 < 订单数量，部分入库
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.PART_ENTRY.getEntryStatus());
        }

        // 5. 核心逻辑：判断出运状态
        // 更新出口订单单据状态
        Integer shipmentStatus = wmsInvoiceQueryService.fullShipment(orderBase.getId());
        orderBase.setShipmentStatus(shipmentStatus);
    }

    public void setOrderStatus(BizExportOrderBase orderBase, List<BizExportOrderProduct> products) {
        // 收款状态 入库状态 出运状态 开票状态 全部都是已完成
        if (Objects.equals(orderBase.getReceiptStatus(), BizOrderCollectionStatusEnum.ALL_COLLECTION.getValue())
                && Objects.equals(orderBase.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
            orderBase.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
        } else {
            BigDecimal totalProductCount = BigDecimal.ZERO;
            BigDecimal giftProductCount = BigDecimal.ZERO;
            // 遍历orderUpsertVo的产品信息，判断当所有产品的产品数量等于赠品数量时，跳过合计金额不能为0的校验
            for (BizExportOrderProduct productInfo : products) {
                totalProductCount = totalProductCount.add(new BigDecimal(productInfo.getQuantity().toString()));
                if (productInfo.getGiveawayCount() != null) {
                    giftProductCount = giftProductCount.add(new BigDecimal(productInfo.getGiveawayCount().toString()));
                }
            }
            boolean allGifts = totalProductCount.compareTo(BigDecimal.ZERO) == 0 && giftProductCount.compareTo(BigDecimal.ZERO) > 0;

            if (allGifts && Objects.equals(orderBase.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
                orderBase.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
            } else {
                orderBase.setDocumentStatus(BizOrderStatusEnum.EXECUTE.getValue());
            }

        }
    }

    /**
     * 校验私海客户权限
     * 发起审批校验，提交时不校验
     * 无审批则提交时校验
     *
     * @param orderUpsertVo 销售订单信息
     * @return 校验结果
     */
    private IResultCode checkCustomerPermission(BizExportOrderUpsertVo orderUpsertVo) {
        BizExportOrderBase base = orderUpsertVo.getBase();
        Long id = base.getId();
        //  已审批的不做校验
        if (Objects.nonNull(id)) {
            BizExportOrderBase baseTmp = getById(id);
            List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.EMPTY.getCode(), PcsFlowStateEnum.AGREED.getCode());
            if (Objects.nonNull(baseTmp) && flowStateList.contains(baseTmp.getFlowState())) {
                return null;
            }
        }
        return customerBaseOrderService.checkCustomerPermission(base.getCustomerId(), 1);
    }
}
