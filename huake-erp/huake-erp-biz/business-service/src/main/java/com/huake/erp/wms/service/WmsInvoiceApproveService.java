package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcel;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcelGroup;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPackingStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizFactoryInvoicePackingParcelGroupService;
import com.huake.erp.business.service.BizFactoryInvoicePackingParcelService;
import com.huake.erp.business.service.BizFactoryInvoiceProductService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.BizNoticeFactoryDirectDeliveryProductVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductSelectVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.NumberCompareUtil;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcel;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroup;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroupRelation;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.internal.model.InvoiceApprovalDownstreamResult;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentBaseGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentProductGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentTradeGenerateVo;
import com.huake.erp.wms.vo.req.WmsPackingGenerateReq;
import com.huake.erp.wms.vo.req.WmsShippingPlanOutboundDeliveryGenerateVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出运计划单审批通过处理类
 *
 * @author heyangyang
 * @since 2025-04-01
 */
@Slf4j
@Service
public class WmsInvoiceApproveService extends ServiceImpl<WmsInvoiceBaseMapper, WmsInvoiceBase> {
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsOutboundDeliveryGenerateService wmsOutboundDeliveryGenerateService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private WmsEntryProductService wmsEntryProductService;
    @Resource
    private BizFactoryInvoiceProductService factoryInvoiceProductService;
    @Resource
    private BizFactoryInvoicePackingParcelGroupService bizFactoryInvoicePackingParcelGroupService;
    @Resource
    private BizFactoryInvoicePackingParcelService bizFactoryInvoicePackingParcelService;
    @Resource
    private WmsDeclarationDocumentsGenerateService wmsDeclarationDocumentsGenerateService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private BizProductSpuSnapshotService spuSnapshotService;
    @Resource
    private SysGeographicalCountryService sysGeographicalCountryService;
    @Resource
    private WmsInvoiceSourceLockService sourceLockService;

    /**
     * 在来源锁内准备审批通过状态。
     *
     * <p>合并出运计划要求根单与全部子单都处于执行中、审批中，随后用一条 CAS SQL
     * 全量推进。已全部审批通过时返回成功且 data 为空，由调用方幂等跳过下游副作用。</p>
     *
     * @param invoiceId 出运计划单 ID
     * @return 本次可继续处理的单据；data 为空表示重复回调
     */
    public BaseResult<WmsInvoiceBase> prepareApproval(Long invoiceId) {
        // 1. 首次读取只用于确定稳定的来源锁集合。
        WmsInvoiceBase initial = baseMapper.queryDetail(invoiceId);
        if (initial == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<WmsInvoiceBase> lockInvoices = sourceInvoices(initial);
        if (lockInvoices.isEmpty()) {
            return BaseResult.ofFailWithArgs(WmsErrorCode.WMS_MERGE_CHILDREN_MISSING, invoiceId);
        }
        sourceLockService.acquire(lockInvoices);

        // 2. 锁内重读并对根单、子单执行全有或全无的状态保护。
        WmsInvoiceBase current = baseMapper.queryDetail(invoiceId);
        if (current == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<WmsInvoiceBase> approvalGroup = approvalGroup(current);
        if (allInState(approvalGroup, BizOrderStatusEnum.EXECUTE.getValue(),
                PcsFlowStateEnum.AGREED.getCode())) {
            log.info("出运计划审批通过回调幂等跳过，invoiceId={}", invoiceId);
            return BaseResult.ofSuccess();
        }
        if (!allInState(approvalGroup, BizOrderStatusEnum.EXECUTE.getValue(),
                PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(WmsErrorCode.NOT_SUBMITTED);
        }
        List<Long> approvalIds = approvalGroup.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        int updatedRows = baseMapper.updateApprovedStatusIfCurrent(approvalIds,
                BizOrderStatusEnum.EXECUTE.getValue(), PcsFlowStateEnum.PENDING.getCode(),
                BizOrderStatusEnum.EXECUTE.getValue(), PcsFlowStateEnum.AGREED.getCode(),
                System.currentTimeMillis());
        if (updatedRows != approvalGroup.size()) {
            return concurrentApprovalResult(invoiceId);
        }
        return BaseResult.ofSuccess(current);
    }

    /**
     * CAS 冲突后区分已由并发回调完成和真实状态变化。
     */
    private BaseResult<WmsInvoiceBase> concurrentApprovalResult(Long invoiceId) {
        WmsInvoiceBase latest = baseMapper.queryDetail(invoiceId);
        if (latest != null && allInState(approvalGroup(latest), BizOrderStatusEnum.EXECUTE.getValue(),
                PcsFlowStateEnum.AGREED.getCode())) {
            log.info("出运计划审批通过回调并发幂等跳过，invoiceId={}", invoiceId);
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(WmsErrorCode.NOT_SUBMITTED);
    }

    /**
     * 获取审批状态必须同步推进的根单和子单。
     */
    private List<WmsInvoiceBase> approvalGroup(WmsInvoiceBase base) {
        if (!Objects.equals(base.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            return List.of(base);
        }
        if (CollUtil.isEmpty(base.getChildren())) {
            return Collections.emptyList();
        }
        List<WmsInvoiceBase> result = Lists.newArrayList(base);
        result.addAll(base.getChildren());
        return result;
    }

    /**
     * 获取来源锁覆盖的实际销售或售后来源单。
     */
    private List<WmsInvoiceBase> sourceInvoices(WmsInvoiceBase base) {
        if (!Objects.equals(base.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            return List.of(base);
        }
        return Optional.ofNullable(base.getChildren()).orElseGet(Collections::emptyList);
    }

    /**
     * 判断审批组全部处于指定状态。
     */
    private boolean allInState(List<WmsInvoiceBase> invoices, Integer billStatus, Integer flowState) {
        return !invoices.isEmpty() && invoices.stream().allMatch(invoice ->
                Objects.equals(invoice.getBillStatus(), billStatus)
                        && Objects.equals(invoice.getFlowState(), flowState));
    }

    /**
     * 出运计划单生成拣配包装单
     *
     * @param base 出运计划单基本信息
     * @return 本次审批生成的普通仓和直发执行单据 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public InvoiceApprovalDownstreamResult downstreamDocumentGeneration(WmsInvoiceBase base) {
        // 获取工厂直发产品数量以及非工厂直发产品数量
        List<WmsInvoiceProduct> directDeliveryBatch = Lists.newArrayList();
        List<WmsInvoiceProduct> nonDirectDeliveryBatch = Lists.newArrayList();
        // 填充直发、非直发数量
        setShipmentNum(base.getInvoiceId(), directDeliveryBatch, nonDirectDeliveryBatch);
        // 出运计划单的拣配状态、出运状态调整
        invoiceToShippingPlan(base, nonDirectDeliveryBatch, directDeliveryBatch);
        // 拣配包装单的生成
        Long packingId = invoiceToPicking(base, nonDirectDeliveryBatch);
        // 出库单的生成
        Long outboundId = invoiceToOutbound(base, directDeliveryBatch);
        // 报关单的生成
        invoiceToCustomsDeclaration(base, directDeliveryBatch);
        return new InvoiceApprovalDownstreamResult(packingId, outboundId);
    }

    /**
     * 更新出运计划单的拣配状态
     *
     * @param base                   出运计划单
     * @param nonDirectDeliveryBatch 非工厂直发产品集合
     * @param directDeliveryBatch    工厂发货产品集合
     */
    private void invoiceToShippingPlan(WmsInvoiceBase base, List<WmsInvoiceProduct> nonDirectDeliveryBatch, List<WmsInvoiceProduct> directDeliveryBatch) {
        // 都是非工厂发货的数据 按照原来逻辑处理 无需做多余的操作
        if (CollUtil.isNotEmpty(nonDirectDeliveryBatch) && CollUtil.isEmpty(directDeliveryBatch)) {
            return;
        }

        // 全部是直发的  拣配状态为无需拣配
        // 及存在非工厂直发的 + 工厂直发的数据 出运状态为部分出运
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(CollUtil.isEmpty(nonDirectDeliveryBatch), WmsInvoiceBase::getPackingStatus, BizPackingStatusEnum.NEED_NOT.getValue())
                .set(CollUtil.isNotEmpty(directDeliveryBatch) && CollUtil.isNotEmpty(nonDirectDeliveryBatch),
                        WmsInvoiceBase::getShipmentStatus, WmsShipmentStatusEnum.PART_OUTBOUND.getStatus())
                .eq(WmsInvoiceBase::getInvoiceId, base.getInvoiceId());
        update(updateWrapper);
    }

    /**
     * 获取工厂直发数量以及非工厂直发数量
     *
     * @param invoiceId              出运计划单id
     * @param directDeliveryBatch    工厂直发数量
     * @param nonDirectDeliveryBatch 非工厂直发数量
     */
    private void setShipmentNum(Long invoiceId, List<WmsInvoiceProduct> directDeliveryBatch, List<WmsInvoiceProduct> nonDirectDeliveryBatch) {
        // 校验是否存在工厂直发信息
        List<WmsInvoiceProduct> pdList = wmsInvoiceProductService.queryByOrderIds(Collections.singletonList(invoiceId));
        // 查询产品在对应销售订单的包装方式
        fillPdPackageSnapshotId(pdList);
        // 新数据(工厂直发以及非直发)的组装方式
        for (WmsInvoiceProduct wmsInvoiceProduct : pdList) {
            List<WmsInvoiceProductSku> skuList = wmsInvoiceProduct.getSkuList();
            List<WmsInvoiceProductSku> directDeliveryList = skuList.stream()
                    .filter(item -> NumberCompareUtil.isGreaterThanZero(item.getSkuPlannedShipmentCount(), item.getDirectDeliveryNum()))
                    .toList();
            handlerQuantityProcess(directDeliveryBatch, wmsInvoiceProduct, directDeliveryList,
                    directDeliveryList.stream().map(WmsInvoiceProductSku::getDirectDeliveryNum), true);
            List<WmsInvoiceProductSku> nonDirectDeliveryList = skuList.stream()
                    .filter(item -> NumberCompareUtil.isGreaterThanZero(item.getSkuPlannedShipmentCount(), item.getNonDirectDeliveryNum()))
                    .toList();
            handlerQuantityProcess(nonDirectDeliveryBatch, wmsInvoiceProduct, nonDirectDeliveryList,
                    nonDirectDeliveryList.stream().map(WmsInvoiceProductSku::getNonDirectDeliveryNum), false);
        }
    }

    /**
     * 非工厂直发数量处理
     *
     * @param deliveryBatch     直发数量/非直发数量集合
     * @param wmsInvoiceProduct 出运计划单产品信息
     * @param deliveryList      过滤后的直发或非直发SKU行
     * @param bigDecimalStream  直发或非直发数量流
     * @param directDelivery    是否工厂直发批次
     */
    private void handlerQuantityProcess(List<WmsInvoiceProduct> deliveryBatch, WmsInvoiceProduct wmsInvoiceProduct,
                                        List<WmsInvoiceProductSku> deliveryList, Stream<BigDecimal> bigDecimalStream,
                                        boolean directDelivery) {
        if (CollUtil.isNotEmpty(deliveryList)) {
            WmsInvoiceProduct directDeliveryPd = new WmsInvoiceProduct();
            BeanUtils.copyProperties(wmsInvoiceProduct, directDeliveryPd);
            BigDecimal directDeliveryNum = bigDecimalStream.reduce(BigDecimal.ZERO, BigDecimal::add);
            directDeliveryPd.setPlannedShipmentCount(directDeliveryNum);
            // 出运SKU按“SKU+备货方式”拆行，下游装箱单、出库单不区分备货方式，生成前先按SKU合并数量
            List<WmsInvoiceProductSku> mergedSkuList = mergeSkuRowsBySkuPd(deliveryList);
            // 合并行按 release v5.20.0 标品/赠品口径重算拆分数量：非直发优先标品，直发用扣除非直发后剩余标品
            mergedSkuList.forEach(sku -> allocateSplitQuantity(sku, directDelivery));
            directDeliveryPd.setSkuList(mergedSkuList);
            deliveryBatch.add(directDeliveryPd);
        }
    }

    /**
     * 按 release v5.20.0 标品/赠品口径分配直发或非直发数量。
     *
     * <p>非工厂直发优先从标品数量分配，不足部分计为赠品；工厂直发使用扣除非直发已分配后
     * 剩余的标品数量，不足部分计为赠品。</p>
     *
     * @param sku            合并后的出运 SKU 行
     * @param directDelivery 是否工厂直发批次
     */
    private void allocateSplitQuantity(WmsInvoiceProductSku sku, boolean directDelivery) {
        BigDecimal deliveryNum = directDelivery
                ? ObjectUtil.defaultIfNull(sku.getDirectDeliveryNum(), BigDecimal.ZERO)
                : ObjectUtil.defaultIfNull(sku.getNonDirectDeliveryNum(), BigDecimal.ZERO);
        BigDecimal totalNormal = ObjectUtil.defaultIfNull(sku.getNormalQuantity(), BigDecimal.ZERO);
        BigDecimal allocatedNormal;
        if (directDelivery) {
            // 扣除非工厂直发已分配后剩余的标品数量
            BigDecimal nonDirectNum = ObjectUtil.defaultIfNull(sku.getNonDirectDeliveryNum(), BigDecimal.ZERO);
            BigDecimal remainingNormal = totalNormal.subtract(nonDirectNum).max(BigDecimal.ZERO);
            allocatedNormal = deliveryNum.min(remainingNormal);
        } else {
            // 非工厂直发优先从标品数量分配
            allocatedNormal = deliveryNum.min(totalNormal);
        }
        sku.setNormalQuantity(allocatedNormal);
        sku.setGiveawayQuantity(deliveryNum.subtract(allocatedNormal));
    }

    /**
     * 将同一SKU按备货方式拆出的多行合并为一行，直发与非直发数量分别累加。
     *
     * <p>出运计划同一SKU可能同时存在库存、生产等多种备货方式行；下游装箱单、出库单的SKU行没有备货方式维度，
     * 若逐行复制，审批后自动库存分配校验“下游单据行数量等于该SKU全部备货桶总量”必然失败，必须按SKU归并数量。</p>
     *
     * @param deliveryList 过滤后的直发或非直发SKU行
     * @return 按SKU合并后的SKU行，顺序与原集合首次出现顺序一致
     */
    private List<WmsInvoiceProductSku> mergeSkuRowsBySkuPd(List<WmsInvoiceProductSku> deliveryList) {
        Map<Long, WmsInvoiceProductSku> mergedBySkuPd = new LinkedHashMap<>();
        for (WmsInvoiceProductSku sku : deliveryList) {
            WmsInvoiceProductSku merged = mergedBySkuPd.get(sku.getSkuPdId());
            if (merged == null) {
                // 首行浅拷贝为合并行，避免直接修改查询出的实体对象
                WmsInvoiceProductSku row = new WmsInvoiceProductSku();
                BeanUtil.copyProperties(sku, row);
                mergedBySkuPd.put(sku.getSkuPdId(), row);
                continue;
            }
            merged.setDirectDeliveryNum(sumQuantity(merged.getDirectDeliveryNum(), sku.getDirectDeliveryNum()));
            merged.setNonDirectDeliveryNum(sumQuantity(merged.getNonDirectDeliveryNum(), sku.getNonDirectDeliveryNum()));
            // 标品/赠品基础数量同步累加，供直发/非直发拆分分配使用（release v5.20.0 拆分口径）
            merged.setNormalQuantity(sumQuantity(merged.getNormalQuantity(), sku.getNormalQuantity()));
            merged.setGiveawayQuantity(sumQuantity(merged.getGiveawayQuantity(), sku.getGiveawayQuantity()));
        }
        return List.copyOf(mergedBySkuPd.values());
    }

    /**
     * 数量累加，空值按零处理。
     *
     * @param total  已累计数量
     * @param addend 本次累加数量
     * @return 累加结果
     */
    private BigDecimal sumQuantity(BigDecimal total, BigDecimal addend) {
        return ObjectUtil.defaultIfNull(total, BigDecimal.ZERO).add(ObjectUtil.defaultIfNull(addend, BigDecimal.ZERO));
    }


    /**
     * 填充产品的包装方式
     *
     * <p>仅需要 pdId 与包装快照 ID 的映射，使用轻量查询；禁止改回详情查询，
     * 其内部会触发可用库存的 WMS 远程调用，导致产品循环内产生远程调用 N+1。</p>
     *
     * @param pdList 产品列表
     */
    public void fillPdPackageSnapshotId(List<WmsInvoiceProduct> pdList) {
        if (CollUtil.isEmpty(pdList)) {
            return;
        }
        Integer saleType = pdList.get(0).getSaleType();
        Long saleId = pdList.get(0).getSaleId();
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleType)) {
            // 内销订单：轻量查询，仅回填 pdId，不查产品详情与可用库存
            List<BizDomesticOrderProduct> products = domesticOrderProductService.listPdLightweightByOrderId(saleId);
            for (WmsInvoiceProduct invoiceProduct : pdList) {
                for (BizDomesticOrderProduct product : products) {
                    if (invoiceProduct.getPdId().equals(product.getPdId())) {
                        invoiceProduct.setPackageSnapshotId(product.getPackageSnapshotId());
                    }
                }
            }
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleType)) {
            // 出口订单：轻量查询，仅回填 pdId，不查产品详情与可用库存
            List<BizExportOrderProduct> products = exportOrderProductService.listPdLightweightByOrderId(saleId);
            for (WmsInvoiceProduct invoiceProduct : pdList) {
                for (BizExportOrderProduct product : products) {
                    if (invoiceProduct.getPdId().equals(product.getPdId())) {
                        invoiceProduct.setPackageSnapshotId(product.getPackageSnapshotId());
                    }
                }
            }
        }
    }

    /**
     * 获取产品快照信息
     *
     * @param base                   出运计划单的id信息
     * @param nonDirectDeliveryBatch 非工厂直发数据
     */
    public Long invoiceToPicking(WmsInvoiceBase base, List<WmsInvoiceProduct> nonDirectDeliveryBatch) {
        if (CollUtil.isEmpty(nonDirectDeliveryBatch)) {
            return null;
        }
        // 基础信息参数
        WmsPackingGenerateReq.SourceInfo sourceInfo = new WmsPackingGenerateReq.SourceInfo();
        sourceInfo.setSourceOrderId(base.getInvoiceId());
        sourceInfo.setSourceOrderCode(base.getBillCode());
        sourceInfo.setSourcePreparedBy(base.getCreateBy());
        sourceInfo.setSourcePreparedName(base.getCreateName());

        if (BizOrderRelateTypeEnum.NORMAL.getValue().equals(base.getInvoiceType())) {
            sourceInfo.setMarkSourceOrderId(base.getSaleId());
            sourceInfo.setMarkSourceOrderType(base.getSaleType());
        }
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(base.getSourceOrderType())) {
            sourceInfo.setAfterSalesOrderId(base.getSourceOrderId());
        }

        List<WmsPackingGenerateReq.ProductInfo> productInfos = Lists.newArrayList();
        nonDirectDeliveryBatch.forEach(pd -> {
            List<WmsInvoiceProductSku> productSkuList = pd.getSkuList();
            if (CollUtil.isEmpty(productSkuList)) {
                log.error("产品{}没有sku信息", pd.getPdId());
                throw new ServiceException(BusinessCenterErrorCode.PRODUCT_INFORMATION_CANNOT_BE_EMPTY);
            }
            WmsPackingGenerateReq.ProductInfo pi = BeanUtil.copyProperties(pd, WmsPackingGenerateReq.ProductInfo.class);
            pi.setSpuSnapshotId(pd.getSpuSnapshotId());
            pi.setSaleOrderId(pd.getSaleId());
            pi.setSaleOrderCode(pd.getSaleCode());
            pi.setSaleOrderType(pd.getSaleType());
            pi.setSalePreparedBy(pd.getSalePreparedBy());
            pi.setSalePreparedName(pd.getSalePreparedName());
            // sku信息
            List<WmsPackingGenerateReq.ProductSkuInfo> skuInfos = Lists.newArrayList();
            productSkuList.forEach(sku -> {
                WmsPackingGenerateReq.ProductSkuInfo skuInfo = new WmsPackingGenerateReq.ProductSkuInfo();
                skuInfo.setSkuSnapshotId(sku.getSkuSnapshotId());
                skuInfo.setSendNum(sku.getNonDirectDeliveryNum());
                skuInfo.setDirectDeliveryNum(BigDecimal.ZERO);
                skuInfo.setNonDirectDeliveryNum(sku.getNonDirectDeliveryNum());
                skuInfo.setNormalQuantity(sku.getNormalQuantity());
                skuInfo.setGiveawayQuantity(sku.getGiveawayQuantity());
                skuInfos.add(skuInfo);
            });
            pi.setSkuList(skuInfos);
            productInfos.add(pi);
        });
        // 拣配包装单生成入参
        WmsPackingGenerateReq generateReq = new WmsPackingGenerateReq();
        generateReq.setSourceInfo(sourceInfo);
        generateReq.setProductInfos(productInfos);
        BaseResult<Long> rs = wmsPackingBaseService.generatePackingInfo(generateReq);
        if (!rs.isSuccess()) {
            log.error("invoiceToPicking generatePackingInfo error, invoiceId: {}, msg: {}", base.getInvoiceId(), rs.getMsg());
            throw new ServiceException(rs.errorCode(), rs.getArgs());
        }
        return rs.getData();
    }

    /**
     * 出运计划单生成出库单 (只有工厂直发的产品数量才会触发)
     *
     * @param base                出运计划单
     * @param directDeliveryBatch 工厂发货数量
     */
    public Long invoiceToOutbound(WmsInvoiceBase base, List<WmsInvoiceProduct> directDeliveryBatch) {
        if (CollUtil.isEmpty(directDeliveryBatch)) {
            return null;
        }
        // 出库单基础信息
        WmsShippingPlanOutboundDeliveryGenerateVo generateVo = buildOutboundDeliveryBase(base, directDeliveryBatch);
        // 填充 售后服务单id
        if (base.getSourceOrderType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            generateVo.setAfterSalesOrderId(base.getSourceOrderId());
        }
        // 填充 创建人\销售制单人信息
        generateVo.setPreparedBy(base.getCreateBy());
        generateVo.setPreparedName(base.getCreateName());
        generateVo.setCreateBy(CommonConstants.SYSTEM_BY);
        // 设置产品信息
        setProduct(generateVo, directDeliveryBatch);
        // 出库单包裹信息
        setParcel(generateVo, directDeliveryBatch);
        return wmsOutboundDeliveryGenerateService.generateShippingPlanOutboundSheet(generateVo);
    }

    /**
     * 出运计划单生成报关单(只有工厂直发的产品数量才会触发)
     * 只出口订单生成
     *
     * @param base                出运计划单
     * @param directDeliveryBatch 工厂发货数量
     */
    private void invoiceToCustomsDeclaration(WmsInvoiceBase base, List<WmsInvoiceProduct> directDeliveryBatch) {
        if (CollUtil.isEmpty(directDeliveryBatch)) {
            return;
        }

        // 只有出口订单生成报关单
        if (!Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), base.getSaleType())) {
            return;
        }
        List<BizExportOrderBase> exportOrderBases = getTotalOrderAmount(base.getInvoiceId());
        WmsDeclarationDocumentGenerateVo generateVo = new WmsDeclarationDocumentGenerateVo();
        // 报关单基础信息
        generateVo.setBaseGenerateVo(declarationDeclarationDocumentBase(base, exportOrderBases));
        // 报关单产品信息
        generateVo.setProductGenerateVos(declarationDeclarationDocumentProduct(directDeliveryBatch, exportOrderBases));
        // 报关单关联的订单id
        List<Long> orderIds = exportOrderBases.stream().map(BizExportOrderBase::getId).toList();
        generateVo.setSaleOrderIds(orderIds);
        // 报关单交易信息
        generateVo.setTradeGenerateVo(declarationDeclarationDocumentTrade(base));
        if (directDeliveryBatch.stream().map(WmsInvoiceProduct::getSaleId).distinct().toList().size() == 1) {
            Long saleFollowerId = followerOrderService.getSaleFollowerId(directDeliveryBatch.get(0).getSaleId(),
                    directDeliveryBatch.get(0).getSaleType(), BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            generateVo.getBaseGenerateVo().setFollowerId(saleFollowerId);
        }
        wmsDeclarationDocumentsGenerateService.generateDeclarationDocumentsFromInvoice(generateVo);

    }

    /**
     * 设置产品信息
     *
     * @param generateVo          出库单基础信息
     * @param directDeliveryBatch 直发的产品信息
     */
    private void setProduct(WmsShippingPlanOutboundDeliveryGenerateVo generateVo, List<WmsInvoiceProduct> directDeliveryBatch) {
        List<WmsOutboundDeliveryProduct> outboundDeliveryProducts = Lists.newArrayList();
        List<WmsOutboundDeliveryProductSku> outboundDeliveryProductSkus = Lists.newArrayList();
        // 获取销售订单的剩余赠品数量
        List<BizSaleOrderProductSelectVo> saleOrderProductSelectVos = directDeliveryBatch.stream().flatMap(d -> {
            List<BizSaleOrderProductSelectVo> saleOrderProductSelectVoList = Lists.newArrayList();
            for (WmsInvoiceProductSku wmsInvoiceProductSku : d.getSkuList()) {
                BizSaleOrderProductSelectVo saleOrderProductSelectVo = new BizSaleOrderProductSelectVo();
                saleOrderProductSelectVo.setOrderId(d.getSaleId());
                saleOrderProductSelectVo.setOrderType(d.getSaleType());
                saleOrderProductSelectVo.setPdId(d.getPdId());
                saleOrderProductSelectVo.setSkuPdId(wmsInvoiceProductSku.getSkuPdId());
                saleOrderProductSelectVoList.add(saleOrderProductSelectVo);
            }
            return saleOrderProductSelectVoList.stream();
        }).collect(Collectors.toList());
//        Map<String, BizSaleOrderProductAmountVo> remindGiveawayCountMap = new HashMap<>();
//        if (CollUtil.isNotEmpty(saleOrderProductSelectVos)) {
//            remindGiveawayCountMap = outboundDeliveryBaseService.getRemindGiveawayCount(saleOrderProductSelectVos, Collections.emptyList());
//        }
        for (WmsInvoiceProduct product : directDeliveryBatch) {
            List<WmsInvoiceProductSku> productSkuList = product.getSkuList();
            if (CollUtil.isEmpty(productSkuList)) {
                log.error("产品{}没有sku信息", product.getPdId());
                throw new ServiceException(BusinessCenterErrorCode.PRODUCT_INFORMATION_CANNOT_BE_EMPTY);
            }
            // 产品信息
            WmsOutboundDeliveryProduct outboundDeliveryProduct = new WmsOutboundDeliveryProduct();
            outboundDeliveryProduct.setOutboundDeliveryProductId(IdWorker.getId());
            BeanUtil.copyProperties(product, outboundDeliveryProduct);
            outboundDeliveryProduct.setBillId(generateVo.getBillId());
            outboundDeliveryProduct.setPackingNum(BigDecimal.ZERO);
            outboundDeliveryProduct.setSaleOrderId(product.getSaleId());
            outboundDeliveryProduct.setSaleOrderCode(product.getSaleCode());
            outboundDeliveryProduct.setSaleOrderType(product.getSaleType());
            outboundDeliveryProduct.setTenantId(generateVo.getTenantId());
            outboundDeliveryProducts.add(outboundDeliveryProduct);
            // 当前SPU产品SKU列表
            List<WmsOutboundDeliveryProductSku> currentProductSkus = Lists.newArrayList();
            // 产品sku信息
            for (WmsInvoiceProductSku productSku : productSkuList) {
                WmsOutboundDeliveryProductSku outboundDeliveryProductSku = new WmsOutboundDeliveryProductSku();
                BeanUtil.copyProperties(productSku, outboundDeliveryProductSku);
                outboundDeliveryProductSku.setOutboundDeliveryProductId(outboundDeliveryProduct.getOutboundDeliveryProductId());
                outboundDeliveryProductSku.setSendNum(productSku.getDirectDeliveryNum());
                outboundDeliveryProductSku.setOutboundDeliveryProductSkuId(IdWorker.getId());
                outboundDeliveryProductSku.setNormalQuantity(productSku.getNormalQuantity());
                outboundDeliveryProductSku.setGiveawayQuantity(productSku.getGiveawayQuantity());
//                String key = product.getSaleId() + ":" + product.getPdId() + ":" + productSku.getSkuPdId();
//                if (remindGiveawayCountMap.containsKey(key)) {
//                    BizSaleOrderProductAmountVo bizSaleOrderProductAmountVo = remindGiveawayCountMap.get(key);
//                    BigDecimal remindNum = bizSaleOrderProductAmountVo.getRemindNum();
//                    BigDecimal remindGiveawayCount = bizSaleOrderProductAmountVo.getRemindGiveawayCount();
//                    if (remindNum.compareTo(outboundDeliveryProductSku.getSendNum()) < 0 && remindGiveawayCount.compareTo(BigDecimal.ZERO) > 0) {
//                        BigDecimal outGiveawayCount = outboundDeliveryProductSku.getSendNum().subtract(remindNum);
//                        outboundDeliveryProductSku.setGiveawayQuantity(outGiveawayCount);
//                        remindNum = BigDecimal.ZERO;
//                        remindGiveawayCount = remindGiveawayCount.subtract(outGiveawayCount);
//                    } else {
//                        remindNum = remindNum.subtract(outboundDeliveryProductSku.getSendNum());
//                        outboundDeliveryProductSku.setGiveawayQuantity(BigDecimal.ZERO);
//                    }
//                    remindGiveawayCountMap.get(key).setRemindNum(remindNum);
//                    remindGiveawayCountMap.get(key).setRemindGiveawayCount(remindGiveawayCount);
//                }
                currentProductSkus.add(outboundDeliveryProductSku);
                outboundDeliveryProductSkus.add(outboundDeliveryProductSku);
            }
            // 设置产品SPU发货数量
            outboundDeliveryProduct.setSendNum(currentProductSkus.stream().map(WmsOutboundDeliveryProductSku::getSendNum).reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        generateVo.setProductList(outboundDeliveryProducts);
        generateVo.setProductSkuList(outboundDeliveryProductSkus);
    }

    /**
     * 出库单包裹信息
     *
     * @param generateVo          出库单基础以及产品信息
     * @param directDeliveryBatch 工厂直发产品信息
     */
    private void setParcel(WmsShippingPlanOutboundDeliveryGenerateVo generateVo, List<WmsInvoiceProduct> directDeliveryBatch) {
        Map<Long, List<WmsInvoiceProduct>> productMap =
                directDeliveryBatch.stream().collect(Collectors.groupingBy(WmsInvoiceProduct::getSaleId));
        // 直发工厂发货单信息
        List<BizNoticeFactoryDirectDeliveryProductVo> bizNoticeFactoryDirectDeliveryProductVos = Lists.newArrayList();
        Map<String, Long> noticeIdSaleMap = new HashMap<>();
        for (Map.Entry<Long, List<WmsInvoiceProduct>> entry : productMap.entrySet()) {
            Long saleId = entry.getKey();
            List<Long> skuPdIdList = entry.getValue().stream().flatMap(v -> v.getSkuList().stream()).map(WmsInvoiceProductSku::getSkuPdId).distinct().toList();
            // 获取到入库单工厂直发产品以及工厂发货单信息
            List<WmsEntryProduct> wmsEntryProducts = wmsEntryProductService.selectFactoryDirectDeliveryBySkuPdIds(saleId, skuPdIdList);
            Map<Long, List<Long>> noticeIdMap = wmsEntryProducts.stream()
                    .collect(Collectors.groupingBy(WmsEntryProduct::getSkuPdId, Collectors.mapping(WmsEntryProduct::getNoticeId, Collectors.toList())));
            entry.getValue().forEach(productInfo -> {
                List<Long> noticeIdList = Lists.newArrayList();
                for (WmsInvoiceProductSku wmsInvoiceProductSku : productInfo.getSkuList()) {
                    noticeIdList.addAll(noticeIdMap.getOrDefault(wmsInvoiceProductSku.getSkuPdId(), Lists.newArrayList()));
                }
                for (Long noticeIdTmp : noticeIdList) {
                    BizNoticeFactoryDirectDeliveryProductVo productInfoAdd = new BizNoticeFactoryDirectDeliveryProductVo();
                    productInfoAdd.setNoticeId(noticeIdTmp);
                    productInfoAdd.setPdId(productInfo.getPdId());
                    productInfoAdd.setSaleId(saleId);
                    bizNoticeFactoryDirectDeliveryProductVos.add(productInfoAdd);
                    noticeIdSaleMap.put(noticeIdTmp + "-" + productInfo.getPdId(), saleId);
                }
            });
        }


        // 拣配包装单包裹id和工厂发货单包裹id对应关系
        Map<Long, Long> correspondingDataMap = Maps.newHashMap();
        List<WmsOutboundDeliveryParcelGroupRelation> insertPackingParcelRelationBatch = Lists.newArrayList();
        // 查询获取包裹信息条件
        List<BizFactoryInvoiceVo> bizReceiptNoticeProducts = factoryInvoiceProductService.getBaseMapper().selectFactoryData(bizNoticeFactoryDirectDeliveryProductVos);
        for (BizFactoryInvoiceVo bizReceiptNoticeProduct : bizReceiptNoticeProducts) {
            Long saleId = noticeIdSaleMap.get(bizReceiptNoticeProduct.getNoticeId() + "-" + bizReceiptNoticeProduct.getPdId());
            bizReceiptNoticeProduct.setSaleId(saleId);
        }

        // 销售订单-
        List<WmsOutboundDeliveryProduct> productList = generateVo.getProductList();
        Map<String, List<BizFactoryInvoiceVo>> spuIdMap = bizReceiptNoticeProducts.stream().collect(Collectors.groupingBy(BizFactoryInvoiceVo::getSaleIdPdId));
        for (WmsOutboundDeliveryProduct wmsOutboundDeliveryProduct : productList) {
            List<BizFactoryInvoiceVo> bizReceiptNoticeProductList = spuIdMap.get(wmsOutboundDeliveryProduct.getSaleOrderId() + "-" + wmsOutboundDeliveryProduct.getPdId());
            if (CollUtil.isEmpty(bizReceiptNoticeProductList)) {
                continue;
            }
            // 修改产品对应的打包数量和包裹状态
            BigDecimal totalSum = bizReceiptNoticeProductList.stream()
                    .map(vo -> vo.getPackingNum().multiply(BigDecimal.valueOf(vo.getParcelGroupCopyNum())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            wmsOutboundDeliveryProduct.setPackingNum(totalSum);

            // 构建包裹组与产品关联关系
            for (BizFactoryInvoiceVo bizReceiptNoticeProduct : bizReceiptNoticeProductList) {
                WmsOutboundDeliveryParcelGroupRelation wmsOutboundDeliveryParcelGroupRelation = new WmsOutboundDeliveryParcelGroupRelation();
                wmsOutboundDeliveryParcelGroupRelation.setParcelGroupId(correspondingDataMap.getOrDefault(bizReceiptNoticeProduct.getParcelGroupId(), IdWorker.getId()));
                wmsOutboundDeliveryParcelGroupRelation.setOutboundDeliveryProductId(wmsOutboundDeliveryProduct.getOutboundDeliveryProductId());
                wmsOutboundDeliveryParcelGroupRelation.setPackingNum(bizReceiptNoticeProduct.getPackingNum());
                insertPackingParcelRelationBatch.add(wmsOutboundDeliveryParcelGroupRelation);
                // 包裹信息
                correspondingDataMap.put(bizReceiptNoticeProduct.getParcelGroupId(), wmsOutboundDeliveryParcelGroupRelation.getParcelGroupId());
            }
        }

        // 新增包裹产品信息
        if (CollUtil.isNotEmpty(insertPackingParcelRelationBatch)) {
            // 包裹组信息
            generateVo.setParcelGroupRelationList(insertPackingParcelRelationBatch);

            List<WmsOutboundDeliveryParcelGroup> insertOutboundDeliveryParcelBatch = Lists.newArrayList();
            List<Long> parcelGroupIdList = correspondingDataMap.keySet().stream().toList();
            List<BizFactoryInvoicePackingParcelGroup> bizFactoryInvoicePackingParcelGroups =
                    bizFactoryInvoicePackingParcelGroupService.listByIds(parcelGroupIdList);

            Map<Long, String> parcelGroupNameMap = Maps.newHashMap();

            // 包裹组包裹关联信息
            List<BizFactoryInvoicePackingParcel> parcelList = bizFactoryInvoicePackingParcelService.getParcelsByGroupIds(parcelGroupIdList);
            List<WmsOutboundDeliveryParcel> insertOutboundDeliveryParcelGroupRelationBatch = Lists.newArrayList();
            for (BizFactoryInvoicePackingParcel bizFactoryInvoicePackingParcel : parcelList) {
                WmsOutboundDeliveryParcel wmsOutboundDeliveryParcel = new WmsOutboundDeliveryParcel();
                BeanUtil.copyProperties(bizFactoryInvoicePackingParcel, wmsOutboundDeliveryParcel);
                wmsOutboundDeliveryParcel.setParcelGroupId(correspondingDataMap.get(bizFactoryInvoicePackingParcel.getParcelGroupId()));
                wmsOutboundDeliveryParcel.setParcelId(IdWorker.getId());
                wmsOutboundDeliveryParcel.setParcelCode(bizFactoryInvoicePackingParcel.getParcelCode());
                insertOutboundDeliveryParcelGroupRelationBatch.add(wmsOutboundDeliveryParcel);
                parcelGroupNameMap.put(correspondingDataMap.get(bizFactoryInvoicePackingParcel.getParcelGroupId()), bizFactoryInvoicePackingParcel.getParcelCode());
            }
            generateVo.setParcelList(insertOutboundDeliveryParcelGroupRelationBatch);


            // 包裹信息
            for (BizFactoryInvoicePackingParcelGroup bizFactoryInvoicePackingParcelGroup : bizFactoryInvoicePackingParcelGroups) {
                WmsOutboundDeliveryParcelGroup wmsOutboundDeliveryParcelGroup = new WmsOutboundDeliveryParcelGroup();
                BeanUtil.copyProperties(bizFactoryInvoicePackingParcelGroup, wmsOutboundDeliveryParcelGroup);
                Long parcelGroupId = correspondingDataMap.get(bizFactoryInvoicePackingParcelGroup.getParcelGroupId());
                wmsOutboundDeliveryParcelGroup.setParcelGroupId(parcelGroupId);
                wmsOutboundDeliveryParcelGroup.setParcelGroupCode(parcelGroupNameMap.getOrDefault(parcelGroupId, StringUtils.EMPTY));
                insertOutboundDeliveryParcelBatch.add(wmsOutboundDeliveryParcelGroup);
            }
            generateVo.setParcelGroupList(insertOutboundDeliveryParcelBatch);
        }
    }

    /**
     * 组装出库单基础信息
     *
     * @param base            出运计划单
     * @param invoiceProducts 出库单产品
     * @return 出库单基础信息
     */
    private WmsShippingPlanOutboundDeliveryGenerateVo buildOutboundDeliveryBase(WmsInvoiceBase base, List<WmsInvoiceProduct> invoiceProducts) {
        WmsShippingPlanOutboundDeliveryGenerateVo generateVo = new WmsShippingPlanOutboundDeliveryGenerateVo();
        Date currDate = new Date();
        generateVo.setBillId(IdWorker.getId());

        SecurityUserInfo user = SecurityUtil.getUser();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTBOUND_SHEET, BizSourceBillTypeEnum.OUTBOUND_SHEET,
                generateVo.getBillId(), generateVo.getBillCode(), user.getOrgId(), user.getTenantId());
        String billCode = codeRuleBillService.getCodeAndValidRepeat(paramVo);
        generateVo.setBillCode(billCode);
        generateVo.setBillDate(currDate);
        generateVo.setSourceBillId(base.getInvoiceId());
        generateVo.setSourceBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        generateVo.setSourceBillCode(base.getBillCode());
        generateVo.setIsDeclareCustoms(base.getIsDeclareCustoms());
        generateVo.setOrderType(base.getSourceOrderType());
        generateVo.setOrderId(base.getSourceOrderId());
        // WMS 动作 39 尚未执行，必须由 Saga 最后一个本地步骤推进为已出库。
        generateVo.setBillStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        generateVo.setOrderFreezeStatus(false);
        generateVo.setCustomerId(base.getCustomerId());
        generateVo.setOriginalCustomerId(base.getOriginalCustomerId());
        generateVo.setCustomerName(base.getCustomerName());
        generateVo.setPlanShippingDate(base.getShipmentDate());
        generateVo.setAddresserId(base.getSourceCreateBy());
        generateVo.setAddresserName(base.getSourceCreateName());
        generateVo.setCurrencyId(base.getCurrencyId());
        generateVo.setCurrencyName(base.getCurrencyName());
        generateVo.setRemarks("");
        generateVo.setOrgId(base.getOrgId());
        generateVo.setApprovalStatus(PcsFlowStateEnum.EMPTY.getCode());
        generateVo.setCollectionStatus(0);
        String saleCode = CollUtil.join(invoiceProducts.stream().map(WmsInvoiceProduct::getSaleCode).distinct().toList(), StrPool.COMMA);
        generateVo.setSaleCode(saleCode);
        String salePreparedName = CollUtil.join(invoiceProducts.stream().map(WmsInvoiceProduct::getSalePreparedName).distinct().toList(), StrPool.COMMA);
        generateVo.setSalePreparedName(salePreparedName);
        generateVo.setSubmitDate(currDate);
        generateVo.setIsFactoryDirect(true);
        generateVo.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        generateVo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        generateVo.setTenantId(base.getTenantId());
        generateVo.setCreateTime(currDate);
        generateVo.setUpdateBy(CommonConstants.SYSTEM_BY);
        generateVo.setUpdateTime(currDate);
        return generateVo;
    }


    /**
     * 报关单生成
     *
     * @param base             出运计划单
     * @param exportOrderBases 销售订单集合
     * @return 报关单基础信息
     */
    private WmsDeclarationDocumentBaseGenerateVo declarationDeclarationDocumentBase(WmsInvoiceBase base,
                                                                                    List<BizExportOrderBase> exportOrderBases) {
        WmsDeclarationDocumentBaseGenerateVo baseGenerateVo = new WmsDeclarationDocumentBaseGenerateVo();
        baseGenerateVo.setSaleIds(
                exportOrderBases.stream()
                        .sorted(Comparator.comparing(BizExportOrderBase::getCreateTime))
                        .map(order -> String.valueOf(order.getId()))
                        .collect(Collectors.joining(","))
        );
        baseGenerateVo.setSaleNo(exportOrderBases.stream()
                .sorted(Comparator.comparing(BizExportOrderBase::getCreateTime))
                .map(BizExportOrderBase::getCode)
                .filter(Objects::nonNull).distinct()
                .collect(Collectors.joining(",")));
        baseGenerateVo.setCustomerId(base.getCustomerId());
        baseGenerateVo.setOriginalCustomerId(base.getOriginalCustomerId());
        baseGenerateVo.setCustomerName(base.getCustomerName());
        BizOrderTransPlanCard transPlanCard = wmsInvoiceQueryService.getTransPlanByInvoiceId(base.getInvoiceId());
        if (Objects.nonNull(transPlanCard)) {
            List<BizOrderTransPlan> crmTransPlans = transPlanCard.getTransPlans().stream()
                    .filter(i -> BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue().equals(i.getTransportationModeId())).toList();
            if (CollUtil.isNotEmpty(crmTransPlans)) {
                baseGenerateVo.setCustomerAddress(crmTransPlans.get(0).getReceivingAddress());
            }
        }
        baseGenerateVo.setCustomerCountryId(base.getCountryId());
        baseGenerateVo.setCustomerCountryName(base.getCountryName());
        baseGenerateVo.setCurrencyId(base.getCurrencyId());
        baseGenerateVo.setCurrencyName(base.getCurrencyName());
        baseGenerateVo.setSourceOrderId(base.getInvoiceId());
        baseGenerateVo.setSourceOrderCode(base.getBillCode());
        baseGenerateVo.setSourceOrderType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        BigDecimal totalOrderAmount = exportOrderBases.stream()
                .map(orderBase -> Optional.ofNullable(orderBase.getTotalOrderAmount()).orElse(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        baseGenerateVo.setTotalOrderAmount(totalOrderAmount);
        baseGenerateVo.setIsFactoryDirect(Boolean.TRUE);
        if (Objects.nonNull(base.getDeliveryDate())) {
            baseGenerateVo.setDeliveryDate(new Date(base.getDeliveryDate()));
        }
        if (CollUtil.isNotEmpty(exportOrderBases)) {
            BizExportOrderBase orderBase = exportOrderBases.get(0);
            baseGenerateVo.setContactName(orderBase.getContactName());
            baseGenerateVo.setContactPhone(orderBase.getContactPhone());
        }
        baseGenerateVo.setSelectedSaleOrderId(null);
        baseGenerateVo.setSelectedSaleType(null);
        return baseGenerateVo;
    }

    /**
     * 获取产品快照信息
     *
     * @param spuSnapshotIds     spu快照id集合
     * @param spuSnapshotService spu快照服务
     * @return spu快照信息
     */
    static Map<Long, BizProductSpuSnapshot> getProductSpuSnapshot(List<Long> spuSnapshotIds, BizProductSpuSnapshotService spuSnapshotService) {
        List<BizProductSpuSnapshot> snapshots = spuSnapshotService.querySpuSnapshotByIds(spuSnapshotIds);
        return snapshots.stream()
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, snapshot -> snapshot));
    }

    /**
     * 获取出口订单的产品以及价格信息
     *
     * @param exportOrderIdList         出口订单id集合
     * @param exportOrderProductService 出口订单产品信息
     * @return 出口订单产品信息
     */
    static Map<String, BigDecimal> getExportOrderProduct(List<Long> exportOrderIdList, BizExportOrderProductService exportOrderProductService) {
        List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.selectPdIdAndUnitPrice(exportOrderIdList);
        exportOrderProducts = exportOrderProducts.stream().peek(pd -> pd.setUnitPrice(pd.getUnitPrice() == null ? BigDecimal.ZERO : pd.getUnitPrice())).toList();
        return exportOrderProducts.stream()
                .collect(Collectors.toMap(pd -> pd.getExportOdId().toString() + pd.getPdId().toString(),
                        BizExportOrderProduct::getUnitPrice, (v1, v2) -> v2));
    }

    /**
     * 生成报关单产品信息
     *
     * @param directDeliveryBatch 需要直发的数据
     * @param exportOrderBases    出口订单集合
     * @return 报关单产品信息
     */
    private List<WmsDeclarationDocumentProductGenerateVo> declarationDeclarationDocumentProduct(List<WmsInvoiceProduct> directDeliveryBatch,
                                                                                                List<BizExportOrderBase> exportOrderBases) {
        List<Long> exportOrderIdList = exportOrderBases.stream().map(BizExportOrderBase::getId).toList();
        Map<String, BigDecimal> pdUnitPriceMap = getExportOrderProduct(exportOrderIdList, exportOrderProductService);
        Map<String, Long> pdPackageSnapshot = getExportOrderProductPackageSnapshot(exportOrderIdList, exportOrderProductService);
        List<WmsDeclarationDocumentProductGenerateVo> result = Lists.newArrayList();

        //查询产品详情信息
        List<Long> pdIds = directDeliveryBatch.stream().map(WmsInvoiceProduct::getPdId).distinct().toList();
        List<PdInfoDetail> pdInfoDetails = pdInfoDetailService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<PdInfoDetail>().in(PdInfoDetail::getPdId, pdIds));
        Map<Long, PdInfoDetail> pdDetailMap = pdInfoDetails.stream()
                .collect(Collectors.toMap(PdInfoDetail::getPdId, p -> p));

        Map<Long, BizProductSpuSnapshot> pdSnapshotMap = WmsInvoiceApproveService
                .getProductSpuSnapshot(directDeliveryBatch.stream().map(WmsInvoiceProduct::getSpuSnapshotId).toList(), spuSnapshotService);
        //查询国家信息
        List<Long> countryIds = pdSnapshotMap.values().stream().map(BizProductSpuSnapshot::getCountryId).toList();
        Map<Long, String> countryMap = new HashMap<>();
        if (CollUtil.isNotEmpty(countryIds)) {
            List<SysGeographicalCountry> countries = sysGeographicalCountryService.
                    list(new LambdaQueryWrapper<SysGeographicalCountry>().in(SysGeographicalCountry::getId, countryIds));
            countryMap = countries.stream()
                    .collect(Collectors.toMap(SysGeographicalCountry::getId, SysGeographicalCountry::getCname));
        }
        for (WmsInvoiceProduct product : directDeliveryBatch) {
            WmsDeclarationDocumentProductGenerateVo productGenerateVo = new WmsDeclarationDocumentProductGenerateVo();
            BeanUtil.copyProperties(product, productGenerateVo);
            productGenerateVo.setSourceSalesOrderId(product.getSaleId());
            productGenerateVo.setSourceSalesOrderCode(product.getSaleCode());
            productGenerateVo.setSpuSnapshotId(product.getSpuSnapshotId());
            // 订单数量
            productGenerateVo.setOrderNum(product.getSkuList().stream().map(WmsInvoiceProductSku::getDirectDeliveryNum).reduce(BigDecimal.ZERO, BigDecimal::add));

            BigDecimal unitPrice = pdUnitPriceMap.get(product.getSaleId().toString() + product.getPdId().toString());
            productGenerateVo.setUnitPrice(unitPrice);
            if (ObjectUtil.isNotNull(unitPrice)) {
                productGenerateVo.setOrderAmount(settingAmountFormat(unitPrice.multiply(productGenerateVo.getOrderNum())));
            }
            Long packageSnapshotId = pdPackageSnapshot.get(product.getSaleId().toString() + product.getPdId().toString());
            productGenerateVo.setPackageSnapshotId(packageSnapshotId);
            // 添加海关编码
            if (pdDetailMap.containsKey(product.getPdId())) {
                PdInfoDetail pdInfoDetail = pdDetailMap.get(product.getPdId());
                productGenerateVo.setCustomsCnName(pdInfoDetail.getCustomsCnName());
                productGenerateVo.setCustomsCode(pdInfoDetail.getCustomsCode());
            }
            if (pdSnapshotMap.containsKey(product.getSpuSnapshotId())) {
                BizProductSpuSnapshot pdSnapshot = pdSnapshotMap.get(product.getSpuSnapshotId());
                productGenerateVo.setOriginCountryId(pdSnapshot.getCountryId());
                if (countryMap.containsKey(pdSnapshot.getCountryId())) {
                    productGenerateVo.setOriginCountry(countryMap.get(pdSnapshot.getCountryId()));
                }
                productGenerateVo.setGoodsSource(pdSnapshot.getPlaceOrigin());
            }
            result.add(productGenerateVo);
        }
        return result;
    }


    public static Map<String, Long> getExportOrderProductPackageSnapshot(List<Long> exportOrderIdList, BizExportOrderProductService exportOrderProductService) {
        List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.selectPdIdAndUnitPrice(exportOrderIdList);
        Map<String, Long> result = new HashMap<>();

        exportOrderProducts.stream()
                .filter(Objects::nonNull)
                .filter(pd -> pd.getExportOdId() != null && pd.getPdId() != null)
                .forEach(pd -> {
                    String key = pd.getExportOdId().toString() + pd.getPdId().toString();
                    // 如果 packageSnapshotId 为 null，put null
                    result.put(key, pd.getPackageSnapshotId());
                });

        return result;
    }

    /**
     * 生成报关单交易信息
     *
     * @param base 出运计划单
     * @return 报关单交易信息
     */
    private WmsDeclarationDocumentTradeGenerateVo declarationDeclarationDocumentTrade(WmsInvoiceBase base) {
        WmsDeclarationDocumentTradeGenerateVo result = new WmsDeclarationDocumentTradeGenerateVo();
        BizOrderTransPlanCard planCard = wmsInvoiceQueryService.getTransPlanByInvoiceId(base.getInvoiceId());
        setTradeGenerate(result, planCard);
        setTradeOtherInfo(base, result);
        return result;
    }

    /**
     * 设置报关单交易其他信息
     *
     * @param base   出运计划单信息
     * @param result 报关单交易信息
     */
    static void setTradeOtherInfo(WmsInvoiceBase base, WmsDeclarationDocumentTradeGenerateVo result) {
        result.setDestinationCountryId(base.getDestinationCountryId());
        result.setDestinationCountry(base.getDestinationCountryName());
        result.setDestinationPortId(base.getDestinationPortId());
        result.setDestinationPort(base.getDestinationPortName());
        result.setShipmentPortId(base.getPortShipmentId());
        result.setShipmentPort(base.getPortShipmentName());
        result.setShipmentCountry(base.getCountryName());
        result.setDeliveryDate(ObjectUtil.isNull(base.getDeliveryDate()) ? null : new Date(base.getDeliveryDate()));
    }

    /**
     * 设置报关单交易信息
     *
     * @param result   报关单交易信息
     * @param planCard 报关单交易信息
     */
    static void setTradeGenerate(WmsDeclarationDocumentTradeGenerateVo result, BizOrderTransPlanCard planCard) {
        if (ObjectUtil.isNotNull(planCard)) {
            List<BizOrderTransPlan> transPlans = planCard.getTransPlans();
            List<BizOrderTransPlan> crmTransPlans = transPlans.stream()
                    .filter(i -> NumberConstants.INTEGER_ONE.equals(i.getTransportationModeId())
                                 && Boolean.TRUE.equals(i.getIsEnabled())).toList();
            if (CollUtil.isNotEmpty(crmTransPlans)) {
                result.setTransportId(crmTransPlans.get(0).getTransportId());
                result.setTransportName(crmTransPlans.get(0).getTransportName());
            }
        }
    }

    /**
     * 获取订单的金额
     *
     * @param invoiceId 出运计划单id
     * @return 销售订单的金额
     */
    private List<BizExportOrderBase> getTotalOrderAmount(Long invoiceId) {
        List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.newArrayList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()),
                invoiceId);
        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return Lists.newArrayList();
        }

        List<Long> orderIds = wmsOrderTraces.stream()
                .filter(item -> item.getOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .map(WmsOrderTrace::getOrderId).toList();

        //获取出口订单信息
        return exportOrderBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizExportOrderBase>().in(BizExportOrderBase::getId, orderIds));
    }


}
