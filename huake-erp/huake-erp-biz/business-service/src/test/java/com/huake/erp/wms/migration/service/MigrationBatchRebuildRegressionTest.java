package com.huake.erp.wms.migration.service;

import com.huake.erp.business.dao.BizSaleReturnProductSkuMapper;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.dao.WmsSaleReturnEntryProductMapper;
import com.huake.erp.wms.dao.WmsTransferInOrderMapper;
import com.huake.erp.wms.dao.WmsTransferOutOrderMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductDetailMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsTransferInOrder;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 退货空计划不能计成功、调拨失败不能清草稿的回归测试，所有持久化均 Mock。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class MigrationBatchRebuildRegressionTest {

    @Mock
    private WmsSaleReturnEntryMapper saleReturnEntryMapper;
    @Mock
    private WmsSaleReturnEntryProductMapper saleReturnEntryProductMapper;
    @Mock
    private BizSaleReturnProductSkuMapper saleReturnProductSkuMapper;
    @Mock
    private WmsTransferOutProductDetailMapper detailMapper;
    @Mock
    private WmsTransferOutOrderMapper transferOutOrderMapper;
    @Mock
    private WmsTransferInOrderMapper transferInOrderMapper;
    @Mock
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Mock
    private MigrationRebuildPersistService rebuildPersistService;
    @InjectMocks
    private SaleReturnBatchRebuildService saleReturnService;
    @InjectMocks
    private TransferOutDetailBatchRebuildService transferService;

    @AfterEach
    void clearContext() {
        SecurityUtil.clearUser();
    }

    @Test
    void saleReturnWithoutEntryProductsDoesNotReportRebuilt() {
        WmsSaleReturnEntry entry = new WmsSaleReturnEntry();
        entry.setEntryId(100L);
        entry.setSourceBillId(101L);
        entry.setTenantId(10L);
        entry.setOrgId(20L);
        when(saleReturnEntryMapper.selectCompletedWithoutBatchRows()).thenReturn(List.of(entry));
        when(saleReturnProductSkuMapper.selectByBillIdsIgnoreTenant(List.of(101L)))
                .thenReturn(List.of(new BizSaleReturnProductSku()));
        when(saleReturnEntryProductMapper.selectByEntryIdsIgnoreTenant(List.of(100L))).thenReturn(List.of());
        var result = saleReturnService.rebuildAllPending(SecurityUserInfo.build(10L, 20L, 30L));
        assertTrue(result.getRebuiltEntryIds().isEmpty());
        assertEquals(0, result.getInsertedBatchRowCount());
        verify(rebuildPersistService, never()).persistSaleReturnBatchRows(anyList(), anyList(), any());
    }

    @Test
    void transferWithMissingAllocationCannotDeleteDownstreamDraft() {
        WmsTransferOutProductDetail detail = new WmsTransferOutProductDetail();
        detail.setId(1L);
        detail.setOrderId(100L);
        detail.setSkuPdId(40L);
        WmsTransferOutOrder order = new WmsTransferOutOrder();
        order.setOrderId(100L);
        order.setTenantId(10L);
        order.setOrgId(20L);
        order.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        WmsTransferInOrder draft = new WmsTransferInOrder();
        draft.setOrderId(200L);
        draft.setSourceOrderId(100L);
        draft.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        when(detailMapper.selectEmptyBatchRows()).thenReturn(List.of(detail));
        when(transferOutOrderMapper.selectOrdersIgnoreTenant(List.of(100L))).thenReturn(List.of(order));
        when(transferInOrderMapper.selectActiveDownstreamBySourceOrderIds(List.of(100L))).thenReturn(List.of(draft));
        when(wmsInvRemoteQueryService.allocatedInventoryBatchQuery(any())).thenReturn(List.of());
        var result = transferService.rebuildAllPending(SecurityUserInfo.build(10L, 20L, 30L));
        assertTrue(result.getRebuiltOrderIds().isEmpty());
        assertEquals(1, result.getFailedOrderMessages().size());
        verify(rebuildPersistService, never()).persistTransferOutDetailRows(anyList(), anyList(), anyList());
    }
}
