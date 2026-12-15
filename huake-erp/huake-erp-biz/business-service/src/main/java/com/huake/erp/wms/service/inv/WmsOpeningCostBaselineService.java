package com.huake.erp.wms.service.inv;

import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmItemRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptItemDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import com.huake.erp.wms.vo.req.WmsInvIbdParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 期初库存成本基线服务。
 *
 * @author kimi0614
 * @since 2026-08-19
 */
@Slf4j
@Service
public class WmsOpeningCostBaselineService {

    private static final int OPENING_RECEIPT_CATEGORY = 2;

    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;

    /**
     * 按 WMS 期初实收事实建立 FIFO 层、FIFO/MWAM 双池和双账入库结转。
     *
     * @param request     期初收货请求
     * @param response    WMS 期初收货结果
     * @param ibdParamMap 导入合并行及其单价
     * @param user        当前用户
     * @return 期初双账结转结果
     */
    public CostSettlementResult settle(
            WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request,
            InboundReceiptConfirmRespDto response,
            Map<String, WmsInvIbdParam> ibdParamMap,
            SecurityUserInfo user) {
        validateRequest(request, response, ibdParamMap, user);
        Map<String, WmsInvIbdParam> paramsByLineKey = paramsByLineKey(ibdParamMap);
        Map<String, InboundReceiptConfirmItemRespDto> responsesByLineKey = response.getItems().stream()
                .collect(Collectors.toMap(InboundReceiptConfirmItemRespDto::getLineKey, Function.identity()));
        List<CostExpectedLine> expectedLines = new ArrayList<>();
        List<CostBusinessAmountLine> amountLines = new ArrayList<>();
        for (InboundReceiptItemDto receiptItem : request.getData().getReceiptItems()) {
            appendCostLine(receiptItem, paramsByLineKey, responsesByLineKey, expectedLines, amountLines);
        }
        if (expectedLines.size() != paramsByLineKey.size()
                || responsesByLineKey.size() != paramsByLineKey.size()) {
            throw invalid();
        }

        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.INBOUND);
        command.setOperationId(request.getOperationId());
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines);
        command.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        command.setTenantId(user.getTenantId());
        command.setOrgId(user.getOrgId());
        command.setPublicOnly(true);
        command.setBusinessSourceType(BizSourceBillTypeEnum.NONE.getValue());
        command.setBusinessSubType(OPENING_RECEIPT_CATEGORY);
        log.info("开始建立期初成本基线，operationId={}，lineCount={}",
                request.getOperationId(), expectedLines.size());
        CostSettlementResult result = costOrchestrationService.settleInbound(command);
        log.info("期初成本基线建立完成，operationId={}，lineCount={}",
                request.getOperationId(), expectedLines.size());
        return result;
    }

    private void appendCostLine(
            InboundReceiptItemDto receiptItem,
            Map<String, WmsInvIbdParam> paramsByLineKey,
            Map<String, InboundReceiptConfirmItemRespDto> responsesByLineKey,
            List<CostExpectedLine> expectedLines,
            List<CostBusinessAmountLine> amountLines) {
        String lineKey = receiptItem.getInboundBillProduct().getLineKey();
        WmsInvIbdParam param = paramsByLineKey.get(lineKey);
        InboundReceiptConfirmItemRespDto response = responsesByLineKey.get(lineKey);
        if (param == null || response == null || response.getWarehouseType() == null
                || !Objects.equals(param.getPdId(), receiptItem.getPdId())
                || !Objects.equals(param.getSkuPdId(), receiptItem.getSkuPdId())
                || !Objects.equals(response.getReceiptCategory(), OPENING_RECEIPT_CATEGORY)
                || response.getReceivedQuantity() == null || response.getReceivedQuantity().signum() <= 0
                || param.getUnitPrice() == null || param.getUnitPrice().signum() < 0) {
            throw invalid();
        }
        CostExpectedLine expected = new CostExpectedLine();
        expected.setLineKey(lineKey);
        expected.setSourceLineId(0L);
        expected.setExecutionLineId(receiptItem.getInboundBillProduct().getInboundBillPdId());
        expected.setPdId(receiptItem.getPdId());
        expected.setSkuPdId(receiptItem.getSkuPdId());
        expected.setWarehouseType(response.getWarehouseType());
        expected.setExpectedQuantity(response.getReceivedQuantity());
        expectedLines.add(expected);

        CostBusinessAmountLine amount = new CostBusinessAmountLine();
        amount.setLineKey(lineKey);
        amount.setBusinessAmount(AmountUtil.multiplySevenPlaces(
                param.getUnitPrice(), response.getReceivedQuantity()));
        amountLines.add(amount);
    }

    private Map<String, WmsInvIbdParam> paramsByLineKey(Map<String, WmsInvIbdParam> ibdParamMap) {
        Map<String, WmsInvIbdParam> result = new LinkedHashMap<>();
        int lineSeq = 1;
        for (WmsInvIbdParam param : ibdParamMap.values()) {
            result.put(String.valueOf(lineSeq), param);
            lineSeq++;
        }
        return result;
    }

    private void validateRequest(
            WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request,
            InboundReceiptConfirmRespDto response,
            Map<String, WmsInvIbdParam> ibdParamMap,
            SecurityUserInfo user) {
        if (request == null || request.getOperationId() == null || request.getOperationId().isBlank()
                || request.getData() == null || request.getData().getReceiptItems() == null
                || request.getData().getReceiptItems().isEmpty() || response == null
                || !Objects.equals(request.getOperationId(), response.getOperationId())
                || response.getItems() == null || response.getItems().isEmpty()
                || ibdParamMap == null || ibdParamMap.isEmpty() || user == null
                || user.getTenantId() == null || user.getOrgId() == null) {
            throw invalid();
        }
    }

    private ServiceException invalid() {
        return new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
    }
}
