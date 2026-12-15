package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 仓库仓位服务类
 *
 * @author heyangyang
 * @since 2025-04-10
 */
@Slf4j
@Service
public class WmsOutboundDeliveryWarehouseService {

    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService wmsOutboundDeliveryProductSkuService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private WmsInvoiceBaseMapper wmsInvoiceBaseMapper;
    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;
    /**
     * 查询产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（2026-08-27 对齐拣配包装
     * allocation/detail），每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param billId           单据id
     * @param packingProductId 产品主键信息
     * @return 仓库仓位信息
     */
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            Long billId, Long packingProductId) {
        log.info("查询出库单产品仓库仓位信息，billId：{}，packingProductId：{}", billId, packingProductId);
        WmsOutboundDeliveryBase wmsOutboundDeliveryBase = outboundDeliveryBaseService.getById(billId);
        if (Objects.isNull(wmsOutboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }

        // 上游单据为拣配包装单：按来源拣配包装单收敛分配查询范围（服务内按包装单产品行
        // 即执行行收敛），与出库确认的扣减范围一致
        if (Objects.equals(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), wmsOutboundDeliveryBase.getSourceBillType())) {
            return wmsPackingBaseService.queryPdInfoFromPosition(
                    wmsOutboundDeliveryBase.getSourceBillId(), packingProductId);
        }

        // 上游为出运计划单
        if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), wmsOutboundDeliveryBase.getSourceBillType())) {
            return queryPdInfoPosition(wmsOutboundDeliveryBase, packingProductId);
        }
        log.info("出库单产品仓库仓位信息查询完成，billId：{}，packingProductId：{}", billId, packingProductId);
        return BaseResult.ofSuccess();
    }

    /**
     * 出运计划单的产品库存等信息
     *
     * <p>出运计划来源为工厂直发，发货数量即直发数量，SKU 级数量下沉页签；
     * 外层为产品行维度静态信息与分配合计，并返回发货数量 sendNum（各页签直发数量
     * 之和）与拣配数量 pickingQty（工厂直发不参与库存拣配，恒为 0），供弹窗顶部
     * 展示（PRD 4.4.2.5.1.2）。</p>
     *
     * @param wmsOutboundDeliveryBase 出库单
     * @param packingProductId        产品主键id
     * @return 库存信息
     */
    private BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoPosition(
            WmsOutboundDeliveryBase wmsOutboundDeliveryBase, Long packingProductId) {
        WmsOutboundDeliveryProduct product = wmsOutboundDeliveryProductService.selectByProductId(packingProductId);
        if (Objects.isNull(product) || !Objects.equals(product.getBillId(), wmsOutboundDeliveryBase.getBillId())) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_QUERY_FAILED);
        }
        List<WmsOutboundDeliveryProductSku> productSkuInfos = wmsOutboundDeliveryProductSkuService.selectSkuByProductIds(Lists.newArrayList(packingProductId));
        if (CollUtil.isEmpty(productSkuInfos)) {
            return BaseResult.ofFail(WmsErrorCode.SKU_INFORMATION_QUERY_FAILED);
        }
        //获取产品档案sku信息
        List<Long> skuPdIds = productSkuInfos.stream().map(WmsOutboundDeliveryProductSku::getSkuPdId).distinct().toList();
        List<PdSkuPageVo> skuPageVos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuPageVos)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_PRODUCT_SEL_ERROR);
        }
        // 已出库按当前 CK 的实物事实定位，兼容分配节点为出运计划或历史出库单的两种数据。
        Map<Long, List<WmsAllocatedInventoryDetailRespVo>> detailsBySku =
                queryDirectWarehouseDetails(wmsOutboundDeliveryBase, product, skuPdIds);
        // 外层为产品行维度静态信息；供应商名称取 SKU 主数据去重唯一值，不一致时置空由前端按页签展示
        List<String> supplierNames = skuPageVos.stream().map(PdSkuPageVo::getSupplierName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        WmsAllocatedInventoryWarehouseRespVo result = new WmsAllocatedInventoryWarehouseRespVo();
        result.setPdId(product.getPdId());
        result.setPdCode(product.getPdCode());
        result.setPdCnName(product.getPdCnName());
        result.setMeterUnitName(product.getMeterUnitName());
        result.setOrderNum(product.getOrderNum());
        result.setSupplierName(supplierNames.size() == 1 ? supplierNames.get(0) : null);
        // 页签顺序保持 SKU 首现顺序，发货/直发/非直发数量下沉页签
        List<WmsAllocatedInventorySkuTabRespVo> skuTabs = new ArrayList<>();
        Map<Long, List<WmsOutboundDeliveryProductSku>> skuPdIdMap = productSkuInfos.stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProductSku::getSkuPdId));
        boolean batchManagementEnabled = batchSwitchService.enabled();
        // 已作废单据的 WMS 分配已随作废释放（分配行 status=2、有效分配量清零），查空是
        // 预期终态而非数据缺失，返回空分配页签避免作废单详情查看报错；未作废单据查空
        // 仍视为分配明细缺失，保持 44111 拦截
        boolean billCancelled = Objects.equals(wmsOutboundDeliveryBase.getBillStatus(),
                BizOrderStatusEnum.CANCELLED.getValue());
        BigDecimal totalAllocatedQty = BigDecimal.ZERO;
        BigDecimal totalSendNum = BigDecimal.ZERO;
        for (Long skuPdId : skuPdIds) {
            WmsOutboundDeliveryProductSku productSkuInfo = skuPdIdMap.get(skuPdId).get(0);
            List<WmsAllocatedInventoryDetailRespVo> allocationItems =
                    detailsBySku.getOrDefault(skuPdId, new ArrayList<>());
            if (CollUtil.isEmpty(allocationItems) && !billCancelled) {
                return BaseResult.ofFailWithArgs(
                        WmsErrorCode.FROZEN_PRODUCT_INVENTORY_INFORMATION_QUERY_FAILED_EXT,
                        productSkuInfo.getSkuPdCode());
            }
            WmsAllocatedPositionUtil.applyBatchDisplay(allocationItems, batchManagementEnabled);
            // 已提交单据按提交时间冻结剩余有效天数，取消提交后按未提交处理恢复实时口径
            WmsAllocatedPositionUtil.applyRemainingDays(allocationItems,
                    WmsAllocatedPositionUtil.toBaseDate(wmsOutboundDeliveryBase.getSubmitDate()),
                    PcsFlowStateEnum.pendingAfter(wmsOutboundDeliveryBase.getApprovalStatus()));
            BigDecimal allocatedQty = allocationItems.stream()
                    .map(WmsAllocatedInventoryDetailRespVo::getAllocatedQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 出运计划来源为工厂直发，发货数量即直发数量
            BigDecimal sendNum = skuPdIdMap.get(skuPdId).stream()
                    .map(WmsOutboundDeliveryProductSku::getSendNum).reduce(BigDecimal.ZERO, BigDecimal::add);
            WmsAllocatedInventorySkuTabRespVo skuTab = new WmsAllocatedInventorySkuTabRespVo();
            skuTab.setSkuPdId(productSkuInfo.getSkuPdId());
            skuTab.setSkuPdCode(productSkuInfo.getSkuPdCode());
            skuTab.setSendNum(sendNum);
            skuTab.setDirectDeliveryNum(sendNum);
            skuTab.setNonDirectDeliveryNum(BigDecimal.ZERO);
            skuTab.setAllocatedQty(allocatedQty);
            skuTab.setAllocationItems(allocationItems);
            skuTabs.add(skuTab);
            totalAllocatedQty = totalAllocatedQty.add(allocatedQty);
            // 外层发货数量=各页签直发数量之和
            totalSendNum = totalSendNum.add(sendNum);
        }
        result.setSendNum(totalSendNum);
        // 工厂直发不参与库存拣配，外层拣配数量恒为 0
        result.setPickingQty(BigDecimal.ZERO);
        result.setAllocatedQty(totalAllocatedQty);
        result.setSkuTabs(skuTabs);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 按本次直发出库的实际事实汇总仓位批次，数量不使用原分配的累计有效量。
     *
     * @param outbound 当前出库单
     * @param product 当前出库产品行，限定合并单内的来源订单
     * @param skuPdIds 当前产品的 SKU 集合
     * @return SKU 对应的仓位批次明细
     */
    private Map<Long, List<WmsAllocatedInventoryDetailRespVo>> queryDirectWarehouseDetails(
            WmsOutboundDeliveryBase outbound, WmsOutboundDeliveryProduct product, List<Long> skuPdIds) {
        WmsInvoiceBase invoice = wmsInvoiceBaseMapper.selectById(outbound.getSourceBillId());
        WmsInvoiceBase source = invoice == null ? null
                : allocationSupport.sourceBaseOf(invoice, product.getSaleOrderId());
        if (source == null || !Objects.equals(invoice.getOrgId(), outbound.getOrgId())
                || !Objects.equals(source.getOrgId(), outbound.getOrgId())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                    outbound.getBillId(), product.getOutboundDeliveryProductId());
        }
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(source.getSourceOrderType());
        sourceBill.setBusinessBillId(source.getSourceOrderId());
        ExecutionBillInfoDto execution = new ExecutionBillInfoDto();
        execution.setExecutionBillType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
        execution.setExecutionBillId(outbound.getBillId());
        OutboundExecutionInventoryBatchQueryReqDto query = new OutboundExecutionInventoryBatchQueryReqDto();
        query.setOrgId(outbound.getOrgId());
        query.setSourceBill(sourceBill);
        query.setExecutionBill(execution);
        query.setSkuPdIds(skuPdIds);
        query.setWarehouseTypes(List.of(WarehouseTypeEnum.FACTORY_DIRECT.getValue()));
        // includeClosed 切换到实际出库明细查询，不依赖分配建立流水的节点身份或当前状态。
        query.setIncludeClosed(Boolean.TRUE);
        List<OutboundExecutionInventoryRespDto> facts =
                wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(query);
        Map<Long, Map<String, WmsAllocatedInventoryDetailRespVo>> rowsBySku = new LinkedHashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            if (fact.getOutboundQty() == null || fact.getOutboundQty().signum() <= 0) {
                continue;
            }
            String key = fact.getWarehouseType() + "|" + fact.getWarehouseId() + "|" + fact.getPositionId()
                    + "|" + fact.getSystemBatchNo() + "|" + fact.getExternalBatchNo();
            Map<String, WmsAllocatedInventoryDetailRespVo> rows =
                    rowsBySku.computeIfAbsent(fact.getSkuPdId(), ignored -> new LinkedHashMap<>());
            WmsAllocatedInventoryDetailRespVo row = rows.computeIfAbsent(key, ignored -> {
                WmsAllocatedInventoryDetailRespVo item = BeanUtil.copyProperties(fact, WmsAllocatedInventoryDetailRespVo.class);
                item.setAllocatedQuantity(BigDecimal.ZERO);
                item.setRemainingDays(WmsAllocatedPositionUtil.resolveRemainingDays(
                        fact.getExpiryDate(), null, LocalDate.now(), true));
                item.setExpiryStatus(WmsAllocatedPositionUtil.resolveExpiryStatus(fact.getExpiryDate(), LocalDate.now(), true));
                return item;
            });
            row.setAllocatedQuantity(row.getAllocatedQuantity().add(fact.getOutboundQty()));
        }
        Map<Long, List<WmsAllocatedInventoryDetailRespVo>> result = new LinkedHashMap<>();
        rowsBySku.forEach((skuId, rows) -> result.put(skuId, new ArrayList<>(rows.values())));
        if (!facts.isEmpty() || Objects.equals(outbound.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue())) {
            return result;
        }
        // 组合动作原子提交，不存在新单只分配未出库的中间态；仅保留旧 CK 分配范围的兼容读取，
        // 不按 LI 全量回退，避免把兄弟直发出库已用的分配误归当前尚未成功执行的 CK。
        List<AllocatedInventoryWarehouseRespDto> legacy = wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(
                outbound.getOrgId(), source.getSourceOrderId(), source.getSourceOrderType(), skuPdIds,
                List.of(WarehouseTypeEnum.FACTORY_DIRECT.getValue()), execution);
        legacy.forEach(item -> result.put(item.getSkuPdId(),
                BeanUtil.copyToList(item.getAllocationDetails(), WmsAllocatedInventoryDetailRespVo.class)));
        return result;
    }

}
