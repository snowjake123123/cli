package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 读取入库确认任务保存的实收明细。
 * 超量入库确认时，将实收数量拆成计划内和超量两行；超量行使用临时产品行ID，仅保存在任务请求中，不写入ERP入库产品表。
 * 入库完成、成本结转及作废冲销时，读取最近一次已成功调用WMS确认入库的任务请求，包括正在更新ERP状态的任务，确保实收明细ID与WMS一致。
 * 没有历史确认请求的旧单据，由调用方使用原入库产品行。
 *
 * @author 杨海生
 * @since 2026-09-10
 */
@Slf4j
@Service
public class EntryConfirmFactService {

    public static final String OVER_LINE_KEY_SUFFIX = ":OVER";

    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaStepService sagaStepService;

    /**
     * 冻结实收行。
     *
     * @param productId        ERP 实际入库产品行 ID
     * @param lineId           冻结报文行 ID（超量行为合成行 ID）
     * @param lineKey          冻结报文行键（超量行为 "productId:OVER"）
     * @param pdId             产品 ID
     * @param skuPdId          SKU ID
     * @param receivedQuantity 该行实收数量
     * @param sourceLineId     来源订单产品行 ID；无来源上下文时为 null
     */
    public record FrozenEntryLine(Long productId, Long lineId, String lineKey, Long pdId, Long skuPdId,
                                  BigDecimal receivedQuantity, Long sourceLineId) {
    }

    /**
     * 读取入库单最近一次确认 Saga 的冻结实收行。
     *
     * <p>不要求实例已完结：完成链路（成本结转、实收落位）在确认 Saga 自身的完成步骤内执行，
     * 此刻实例仍是执行中状态；只要确认远程步骤已成功，冻结行即代表 WMS 已建立的库存事实。
     * 最近一次确认步骤未成功的单据没有对应的 WMS 事实，返回 null 由调用方回退。</p>
     *
     * @param orgId         组织 ID
     * @param entryBillType 入库单业务类型
     * @param entryId       入库单 ID
     * @return 冻结实收行；无确认成功 Saga 或报文缺失时返回 null，调用方回退单据行
     */
    public List<FrozenEntryLine> latestConfirmedLines(Long orgId, Integer entryBillType, Long entryId) {
        return latestConfirmedLinesBatch(orgId, entryBillType, List.of(entryId)).get(entryId);
    }

    /**
     * 批量读取每张入库单最近一次确认任务保存的请求；不能将更早的成功任务当作最近一次任务已经成功。
     *
     * @param orgId 当前组织
     * @param entryBillType 入库单业务类型
     * @param entryIds 入库单主键集合
     * @return 入库单ID到确认请求中的实收明细；最近一次确认失败或请求缺失时不返回该单
     */
    public Map<Long, List<FrozenEntryLine>> latestConfirmedLinesBatch(
            Long orgId, Integer entryBillType, Collection<Long> entryIds) {
        if (entryIds == null || entryIds.isEmpty()) {
            return Map.of();
        }
        // 1. 一次加载全部确认任务，按主键倒序为每张入库单选择最近一次确认。
        List<SagaInstance> sagas = sagaService.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, entryBillType)
                .in(SagaInstance::getBusinessId, entryIds)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SUBMIT.getEventType())
                .eq(SagaInstance::getOrgId, orgId)
                .orderByDesc(SagaInstance::getId));
        Map<Long, SagaInstance> latest = new LinkedHashMap<>();
        sagas.forEach(saga -> latest.putIfAbsent(saga.getBusinessId(), saga));
        if (latest.isEmpty()) {
            return Map.of();
        }
        // 2. 批量读取第一个入库执行步骤，只有确认成功且请求完整的记录才能用于匹配入库实收来源。
        List<Long> sagaIds = latest.values().stream().map(SagaInstance::getId).toList();
        Map<Long, SagaStep> confirms = sagaStepService.list(new LambdaQueryWrapper<SagaStep>()
                        .in(SagaStep::getSagaInstanceId, sagaIds)
                        .eq(SagaStep::getStepNo, 1).eq(SagaStep::getStepPhase, 1))
                .stream().collect(Collectors.toMap(SagaStep::getSagaInstanceId, Function.identity()));
        Map<Long, List<FrozenEntryLine>> result = new LinkedHashMap<>();
        for (Map.Entry<Long, SagaInstance> entry : latest.entrySet()) {
            SagaStep confirm = confirms.get(entry.getValue().getId());
            if (confirm == null || !SagaStepStatusEnum.SUCCEEDED.getValue().equals(confirm.getStepStatus())
                    || confirm.getRequestPayload() == null || confirm.getRequestPayload().isBlank()) {
                continue;
            }
            List<FrozenEntryLine> lines = parse(confirm.getRequestPayload());
            if (!lines.isEmpty()) {
                result.put(entry.getKey(), lines);
            }
        }
        log.debug("各入库单最近一次确认任务中的成功入库请求查询完成，entryCount={}，confirmedCount={}", entryIds.size(), result.size());
        return result;
    }

    private List<FrozenEntryLine> parse(String payload) {
        JSONObject request = JSON.parseObject(payload);
        JSONObject data = request == null ? null : request.getJSONObject("data");
        JSONArray items = data == null ? null : data.getJSONArray("receiptItems");
        List<FrozenEntryLine> lines = new ArrayList<>();
        if (items == null) {
            return lines;
        }
        for (int i = 0; i < items.size(); i++) {
            JSONObject item = items.getJSONObject(i);
            JSONObject inboundLine = item.getJSONObject("inboundBillProduct");
            Long lineId = inboundLine == null ? null : inboundLine.getLong("inboundBillPdId");
            String lineKey = inboundLine == null ? null : inboundLine.getString("lineKey");
            if (lineId == null || lineKey == null || lineKey.isBlank()) {
                continue;
            }
            JSONObject sourceLine = item.getJSONObject("sourceBillProduct");
            lines.add(new FrozenEntryLine(parseProductId(lineKey), lineId, lineKey, item.getLong("pdId"),
                    item.getLong("skuPdId"), item.getBigDecimal("receivedQuantity"),
                    sourceLine == null ? null : sourceLine.getLong("sourceBillPdId")));
        }
        return lines;
    }

    /**
     * 从冻结行键还原实际入库产品行：计划内行是纯行 ID，超量行是 "行ID:OVER"。
     */
    private Long parseProductId(String lineKey) {
        int suffixIndex = lineKey.indexOf(OVER_LINE_KEY_SUFFIX);
        return Long.parseLong(suffixIndex > 0 ? lineKey.substring(0, suffixIndex) : lineKey);
    }
}
