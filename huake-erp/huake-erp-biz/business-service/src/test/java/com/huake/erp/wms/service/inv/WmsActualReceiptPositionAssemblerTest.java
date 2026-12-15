package com.huake.erp.wms.service.inv;

import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * WMS 实际入库仓位批次组装器测试。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@ExtendWith(MockitoExtension.class)
class WmsActualReceiptPositionAssemblerTest {

    @Mock
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Mock
    private SysWarehousePositionService sysWarehousePositionService;
    @InjectMocks
    private WmsActualReceiptPositionAssembler assembler;

    @Test
    void shouldAggregateReceiptAndReverseAndIgnoreUnexpectedAction() {
        when(wmsInvRemoteQueryService.actualReceiptBatchQuery(any())).thenReturn(List.of(
                receipt(3, "20"), receipt(4, "5"), receipt(99, "100")));

        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.of(1L, 11,
                100L, "RK-001", 10L, List.of(WmsActualReceiptProductLineReqVo.of(200L, 300L, 400L)));

        Map<Long, List<WmsActualReceiptPositionRespVo>> result = assembler.queryNetPositions(command);

        assertThat(result.get(200L)).singleElement().satisfies(position -> {
            assertThat(position.getQuantity()).isEqualByComparingTo("15");
            assertThat(position.getSystemBatchNo()).isEqualTo("SB-1");
            assertThat(position.getSystemBatchType()).isEqualTo(1);
            assertThat(position.getProductionDate()).isEqualTo(LocalDate.of(2026, 8, 1));
            assertThat(position.getExpiryDate()).isEqualTo(LocalDate.of(2027, 8, 1));
        });
    }

    private ActualReceiptRespDto receipt(Integer actionType, String quantity) {
        ActualReceiptRespDto receipt = new ActualReceiptRespDto();
        receipt.setRequestKey("200");
        receipt.setActionType(actionType);
        receipt.setPositionId(0L);
        receipt.setSystemBatchNo("SB-1");
        receipt.setSystemBatchType(1);
        receipt.setExternalBatchNo("EB-1");
        receipt.setProductionDate(LocalDate.of(2026, 8, 1));
        receipt.setExpiryDate(LocalDate.of(2027, 8, 1));
        receipt.setQuantity(new BigDecimal(quantity));
        return receipt;
    }
}
