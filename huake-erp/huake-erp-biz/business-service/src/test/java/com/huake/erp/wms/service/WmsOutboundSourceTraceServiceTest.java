package com.huake.erp.wms.service;

import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmOutsourcingEntryProductMapper;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.dao.PmProductionEntryProductMapper;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.dao.WmsEntryProductMapper;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsOutboundSaleSupplyInfoVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductSkuInfoVo;
import com.huake.erp.wms.vo.resp.WmsOutboundProductVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WmsOutboundSourceTraceServiceTest {

    private WmsInvRemoteQueryService remoteQueryService;
    private WmsOutboundDeliveryProductService outboundProductService;
    private BizDomesticOrderProductService domesticOrderProductService;
    private WmsEntryBaseMapper entryBaseMapper;
    private WmsEntryProductMapper entryProductMapper;
    private WmsInvoiceProductService invoiceProductService;
    private WmsInvoiceBaseMapper invoiceBaseMapper;
    private WmsOutboundSourceTraceService service;

    /**
     * DecimalFormatUtil 依赖 SystemConfigCache 静态初始化 Spring 上下文，单测无容器，
     * 按系统配置缺失语义（金额原值返回）桩化。
     */
    private MockedStatic<DecimalFormatUtil> decimalFormatUtil;

    @BeforeEach
    void setUp() {
        decimalFormatUtil = mockStatic(DecimalFormatUtil.class);
        decimalFormatUtil.when(() -> DecimalFormatUtil.settingAmountFormat(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service = new WmsOutboundSourceTraceService();
        remoteQueryService = mock(WmsInvRemoteQueryService.class);
        outboundProductService = mock(WmsOutboundDeliveryProductService.class);
        domesticOrderProductService = mock(BizDomesticOrderProductService.class);
        entryBaseMapper = mock(WmsEntryBaseMapper.class);
        entryProductMapper = mock(WmsEntryProductMapper.class);
        invoiceProductService = mock(WmsInvoiceProductService.class);
        ReflectionTestUtils.setField(service, "remoteQueryService", remoteQueryService);
        ReflectionTestUtils.setField(service, "outboundProductService", outboundProductService);
        ReflectionTestUtils.setField(service, "domesticOrderProductService", domesticOrderProductService);
        ReflectionTestUtils.setField(service, "entryBaseMapper", entryBaseMapper);
        ReflectionTestUtils.setField(service, "entryProductMapper", entryProductMapper);
        ReflectionTestUtils.setField(service, "invoiceProductService", invoiceProductService);
        ReflectionTestUtils.setField(service, "productionEntryMapper", mock(PmProductionEntryMapper.class));
        ReflectionTestUtils.setField(service, "productionEntryProductMapper",
                mock(PmProductionEntryProductMapper.class));
        ReflectionTestUtils.setField(service, "outsourcingEntryMapper", mock(PmOutsourcingEntryMapper.class));
        ReflectionTestUtils.setField(service, "outsourcingEntryProductMapper",
                mock(PmOutsourcingEntryProductMapper.class));
        ReflectionTestUtils.setField(service, "otherInOrderMapper", mock(WmsOtherInOrderMapper.class));
        // 占用域出运计划单头查询（TX-157 来源链解析），缺失注入会在非售后场景 NPE
        invoiceBaseMapper = mock(WmsInvoiceBaseMapper.class);
        ReflectionTestUtils.setField(service, "invoiceBaseMapper", invoiceBaseMapper);
    }

    @AfterEach
    void tearDown() {
        decimalFormatUtil.close();
    }

    @Test
    void groupsPhysicalBatchesByPurchaseOrderAndCalculatesAmounts() {
        WmsOutboundDeliveryBase delivery = delivery();
        WmsOutboundProductVo product = productVo();
        // 赠品按 SKU 行业务数分摊，与事实仓别无关（标品/赠品同仓混合分配）
        product.getSkuInfoVos().get(0).setGiveawayQuantity(new BigDecimal("3"));
        stubPurchaseTrace(List.of(fact(1000L, 1100L, "SB-1", 1, "2"),
                        fact(1001L, 1101L, "SB-2", 2, "3")),
                List.of(entry(1000L), entry(1001L)),
                List.of(entryProduct(1100L, 1000L, "10", "12", null, "2"),
                        entryProduct(1101L, 1001L, "20", null, "45", "3")));

        service.fillSourceTrace(delivery, List.of(product));

        WmsOutboundProductSkuInfoVo sku = product.getSkuInfoVos().get(0);
        assertEquals("NORMAL", sku.getSourceTraceStatus());
        assertEquals(1, sku.getSupplyInfos().size());
        WmsOutboundSaleSupplyInfoVo source = sku.getSupplyInfos().get(0);
        assertEquals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), source.getSupplyOrderType());
        assertEquals(7000L, source.getSupplyOrderId());
        assertEquals(0, source.getOutboundCount().compareTo(new BigDecimal("5")));
        assertEquals(0, source.getGiveawayQuantity().compareTo(new BigDecimal("3")));
        assertEquals(0, source.getEntryUnitPrice().compareTo(new BigDecimal("16")));
        assertEquals(0, source.getEntryCost().compareTo(new BigDecimal("69")));
        assertEquals(2, source.getStandardInboundBillCount());
        assertEquals(2, source.getSystemBatchCount());
        assertTrue(source.getEntryUnitPriceComplete());
        assertTrue(source.getEntryCostComplete());

        ArgumentCaptor<OutboundExecutionInventoryBatchQueryReqDto> captor =
                ArgumentCaptor.forClass(OutboundExecutionInventoryBatchQueryReqDto.class);
        verify(remoteQueryService).outboundExecutionInventoryBatchQuery(captor.capture());
        assertEquals(List.of(500L), captor.getValue().getSourceBillProductIds());
        // 执行行按直发写入口径传出运计划产品行；历史迁移流水的执行行锚是出库产品行，
        // 双口径召回（主锚+回退锚）保证两种口径的流水都能命中
        assertThat(captor.getValue().getExecutionBillProductIds())
                .containsExactlyInAnyOrder(350L, 300L);
        assertEquals(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(),
                captor.getValue().getExecutionBill().getExecutionBillType());
    }

    @Test
    void allocatesSkuGiveawayOnStandardWarehouseFacts() {
        WmsOutboundProductVo product = productVo();
        product.getSkuInfoVos().get(0).setGiveawayQuantity(BigDecimal.ONE);
        stubPurchaseTrace(List.of(fact(1000L, 1100L, "SB-1", 1, "2")),
                List.of(entry(1000L)),
                List.of(entryProduct(1100L, 1000L, "10", "12", null, "2")));

        service.fillSourceTrace(delivery(), List.of(product));

        WmsOutboundSaleSupplyInfoVo source = product.getSkuInfoVos().get(0).getSupplyInfos().get(0);
        assertEquals(0, source.getOutboundCount().compareTo(new BigDecimal("2")));
        assertEquals(0, source.getGiveawayQuantity().compareTo(BigDecimal.ONE));
    }

    @Test
    void splitsGiveawayAcrossPurchaseOrdersStandardFirst() {
        WmsOutboundProductVo product = productVo();
        product.getSkuInfoVos().get(0).setGiveawayQuantity(new BigDecimal("2"));
        WmsEntryBase secondEntry = entry(1001L);
        secondEntry.setSourceBillId(7001L);
        secondEntry.setSourceBillCode("PO-7001");
        stubPurchaseTrace(List.of(fact(1000L, 1100L, "SB-1", 1, "3"),
                        fact(1001L, 1101L, "SB-2", 1, "2")),
                List.of(entry(1000L), secondEntry),
                List.of(entryProduct(1100L, 1000L, "10", "12", null, "3"),
                        entryProduct(1101L, 1001L, "20", null, "45", "2")));

        service.fillSourceTrace(delivery(), List.of(product));

        List<WmsOutboundSaleSupplyInfoVo> sources = product.getSkuInfoVos().get(0).getSupplyInfos();
        assertEquals(2, sources.size());
        assertEquals(7000L, sources.get(0).getSupplyOrderId());
        assertEquals(0, sources.get(0).getGiveawayQuantity().compareTo(BigDecimal.ZERO));
        assertEquals(7001L, sources.get(1).getSupplyOrderId());
        assertEquals(0, sources.get(1).getGiveawayQuantity().compareTo(new BigDecimal("2")));
    }

    @Test
    void capsGiveawayAtTracedQuantity() {
        WmsOutboundProductVo product = productVo();
        product.getSkuInfoVos().get(0).setGiveawayQuantity(new BigDecimal("5"));
        stubPurchaseTrace(List.of(fact(1000L, 1100L, "SB-1", 1, "2")),
                List.of(entry(1000L)),
                List.of(entryProduct(1100L, 1000L, "10", "12", null, "2")));

        service.fillSourceTrace(delivery(), List.of(product));

        WmsOutboundSaleSupplyInfoVo source = product.getSkuInfoVos().get(0).getSupplyInfos().get(0);
        assertEquals(0, source.getOutboundCount().compareTo(new BigDecimal("2")));
        assertEquals(0, source.getGiveawayQuantity().compareTo(new BigDecimal("2")));
    }

    @Test
    void nullSkuGiveawayAllocatesZero() {
        WmsOutboundProductVo product = productVo();
        stubPurchaseTrace(List.of(fact(1000L, 1100L, "SB-1", 1, "2")),
                List.of(entry(1000L)),
                List.of(entryProduct(1100L, 1000L, "10", "12", null, "2")));

        service.fillSourceTrace(delivery(), List.of(product));

        WmsOutboundSaleSupplyInfoVo source = product.getSkuInfoVos().get(0).getSupplyInfos().get(0);
        assertEquals(0, source.getOutboundCount().compareTo(new BigDecimal("2")));
        assertEquals(0, source.getGiveawayQuantity().compareTo(BigDecimal.ZERO));
    }

    @Test
    void giveawayAllocationIsIndependentOfFactOrder() {
        WmsOutboundProductVo product = productVo();
        product.getSkuInfoVos().get(0).setGiveawayQuantity(new BigDecimal("2"));
        WmsEntryBase secondEntry = entry(1001L);
        secondEntry.setSourceBillId(7001L);
        secondEntry.setSourceBillCode("PO-7001");
        // 事实按 7001 在前返回，分摊与展示仍按单据 ID 稳定排序
        stubPurchaseTrace(List.of(fact(1001L, 1101L, "SB-2", 1, "2"),
                        fact(1000L, 1100L, "SB-1", 1, "3")),
                List.of(secondEntry, entry(1000L)),
                List.of(entryProduct(1101L, 1001L, "20", null, "45", "2"),
                        entryProduct(1100L, 1000L, "10", "12", null, "3")));

        service.fillSourceTrace(delivery(), List.of(product));

        List<WmsOutboundSaleSupplyInfoVo> sources = product.getSkuInfoVos().get(0).getSupplyInfos();
        assertEquals(2, sources.size());
        assertEquals(7000L, sources.get(0).getSupplyOrderId());
        assertEquals(0, sources.get(0).getGiveawayQuantity().compareTo(BigDecimal.ZERO));
        assertEquals(7001L, sources.get(1).getSupplyOrderId());
        assertEquals(0, sources.get(1).getGiveawayQuantity().compareTo(new BigDecimal("2")));
    }

    private void stubPurchaseTrace(List<OutboundExecutionInventoryRespDto> facts,
                                   List<WmsEntryBase> entries, List<WmsEntryProduct> entryProducts) {
        BizDomesticOrderProduct sourceProduct = new BizDomesticOrderProduct();
        sourceProduct.setId(500L);
        sourceProduct.setPdId(200L);
        when(domesticOrderProductService.listPdLightweightByOrderId(100L))
                .thenReturn(List.of(sourceProduct));
        // 直发出库单（来源=出运计划单）执行行锚定出运计划产品行 350，与出库产品行 300 不同
        WmsInvoiceProduct invoiceProduct = new WmsInvoiceProduct();
        invoiceProduct.setInvoiceProductId(350L);
        invoiceProduct.setInvoiceId(900L);
        invoiceProduct.setSaleType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        invoiceProduct.setSaleId(100L);
        invoiceProduct.setPdId(200L);
        when(invoiceProductService.queryByOrderId(900L)).thenReturn(List.of(invoiceProduct));
        when(outboundProductService.listByBillId(900L)).thenReturn(List.of(outboundProduct()));
        when(remoteQueryService.outboundExecutionInventoryBatchQuery(any())).thenReturn(facts);
        when(entryBaseMapper.selectByIds(any(Collection.class))).thenReturn(entries);
        when(entryProductMapper.selectByIds(any(Collection.class))).thenReturn(entryProducts);
    }

    private WmsOutboundDeliveryBase delivery() {
        WmsOutboundDeliveryBase delivery = new WmsOutboundDeliveryBase();
        delivery.setBillId(900L);
        delivery.setBillCode("OUT-900");
        delivery.setPreparedBy(901L);
        delivery.setOrgId(1L);
        delivery.setSourceBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        // 直发出库单的 sourceBillId 即出运计划 invoiceId，执行行锚按其查产品行映射
        delivery.setSourceBillId(900L);
        delivery.setBillStatus(WmsOutboundStatusEnum.ALL_OUTBOUND.getValue());
        return delivery;
    }

    private WmsOutboundDeliveryProduct outboundProduct() {
        WmsOutboundDeliveryProduct product = new WmsOutboundDeliveryProduct();
        product.setOutboundDeliveryProductId(300L);
        product.setBillId(900L);
        product.setSaleOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        product.setSaleOrderId(100L);
        product.setSaleOrderCode("SALE-100");
        product.setSalePreparedBy(101L);
        product.setSalePreparedName("sale creator");
        product.setPdId(200L);
        return product;
    }

    private WmsOutboundProductVo productVo() {
        WmsOutboundProductVo product = new WmsOutboundProductVo();
        product.setOutboundDeliveryProductId(300L);
        product.setSaleOrderId(100L);
        product.setSaleOrderCode("SALE-100");
        product.setSaleOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        product.setSalePreparedName("sale creator");
        product.setPdId(200L);
        product.setOrderNum(BigDecimal.TEN);
        WmsOutboundProductSkuInfoVo sku = new WmsOutboundProductSkuInfoVo();
        sku.setSkuPdId(400L);
        product.setSkuInfoVos(List.of(sku));
        return product;
    }

    private OutboundExecutionInventoryRespDto fact(Long entryId, Long entryLineId,
                                                    String batchNo, Integer warehouseType,
                                                    String quantity) {
        OutboundExecutionInventoryRespDto fact = new OutboundExecutionInventoryRespDto();
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        sourceBill.setBusinessBillId(100L);
        fact.setSourceBill(sourceBill);
        fact.setSourceLineId(500L);
        fact.setExecutionLineId(350L);
        fact.setPdId(200L);
        fact.setSkuPdId(400L);
        fact.setWarehouseType(warehouseType);
        fact.setEffectiveAllocationQty(new BigDecimal(quantity));
        fact.setOutboundQty(new BigDecimal(quantity));
        fact.setSystemBatchNo(batchNo);
        InboundBillInfoDto inboundBill = new InboundBillInfoDto();
        inboundBill.setInboundBillType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        inboundBill.setInboundBillId(entryId);
        inboundBill.setInboundBillCode("IN-" + entryId);
        fact.setSystemBatchInboundBill(inboundBill);
        InboundBillProductInfoDto inboundProduct = new InboundBillProductInfoDto();
        inboundProduct.setInboundBillPdId(entryLineId);
        fact.setSystemBatchInboundBillProduct(inboundProduct);
        return fact;
    }

    private WmsEntryBase entry(Long entryId) {
        WmsEntryBase entry = new WmsEntryBase();
        entry.setEntryId(entryId);
        entry.setSourceBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        entry.setSourceBillId(7000L);
        entry.setSourceBillCode("PO-7000");
        entry.setSourceBillPreparedName("purchase creator");
        return entry;
    }

    private WmsEntryProduct entryProduct(Long id, Long entryId, String price,
                                         String unitCost, String totalCost,
                                         String inboundQuantity) {
        WmsEntryProduct product = new WmsEntryProduct();
        product.setId(id);
        product.setOrderId(entryId);
        product.setPdId(200L);
        product.setSkuPdId(400L);
        product.setEntryUnitPrice(new BigDecimal(price));
        product.setCostUnitPrice(unitCost == null ? null : new BigDecimal(unitCost));
        product.setEntryCost(totalCost == null ? null : new BigDecimal(totalCost));
        product.setWarehouseEntryCount(new BigDecimal(inboundQuantity));
        return product;
    }
}
