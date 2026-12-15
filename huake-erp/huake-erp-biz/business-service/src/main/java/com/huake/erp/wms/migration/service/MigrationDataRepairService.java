package com.huake.erp.wms.migration.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairItemReqDto;
import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairReqDto;
import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.MigrationDataRepairMapper;
import com.huake.erp.wms.migration.model.MigrationEcommerceAnchorRow;
import com.huake.erp.wms.vo.resp.MigrationDataRepairRespVo;
import com.huake.erp.wms.vo.resp.SpecialCostLayerRepairRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 迁移错位数据统一修复服务（TX-174/TX-175，一次性数据修复编排入口）。
 *
 * <p>不修改任何迁移回放逻辑，仅按迁移产生的错误数据形态做存量修正，接口在
 * uat/线上按需执行，执行后数据恢复正常。内部两段：</p>
 *
 * <ul>
 *   <li>段一 电商占用行锚：跨租户枚举订单（135/136）SKU 行到产品行/出库单 SKU 行的
 *       映射（歧义跳过并上报），按业务键推给 WMS 内部修正端点按旧锚 CAS 改写，
 *       修复迁移把占用行锚写成订单 SKU 行导致的出库动作 14 拦截 51008；</li>
 *   <li>段二 专项成本缺口：跨租户按 WMS 现存专项归属余量从公共成本层（空批次兜底）
 *       拆分补建专项层/池，修复专项维度结转成本 44933 死循环，异步分批受理。</li>
 * </ul>
 *
 * <p>dryRun=true 只演练段一（不落任何更新）且段二不受理；两段均幂等可重跑。</p>
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@Slf4j
@Service
public class MigrationDataRepairService {

    /**
     * 推送 WMS 修正的分批大小（单批单事务，失败可整段重跑收敛）。
     */
    private static final int WMS_CHUNK_SIZE = 200;

    @Resource
    private MigrationDataRepairMapper dataRepairMapper;

    @Resource
    private MigrationWmsClient migrationWmsClient;

    @Resource
    private MigrationSpecialCostGapRepairService specialCostGapRepairService;

    /**
     * 执行迁移错位数据修复（跨租户全量，一次执行收敛全部存量）。
     *
     * @param dryRun 演练模式：只统计不更新，专项成本段不受理
     * @return 两段修复回执
     */
    public MigrationDataRepairRespVo repair(Boolean dryRun) {
        boolean rehearsal = Boolean.TRUE.equals(dryRun);
        MigrationDataRepairRespVo response = new MigrationDataRepairRespVo();
        response.setDryRun(rehearsal);
        response.setEcommerceAnchorRepair(repairEcommerceAnchors(rehearsal));
        if (rehearsal) {
            // 段二为异步幂等拆分，演练不受理；实际执行与重复执行均安全
            response.setMessage("演练完成：仅统计电商行锚修正面，专项成本段未受理");
        } else {
            SpecialCostLayerRepairRespVo costReceipt = specialCostGapRepairService.repair();
            response.setSpecialCostGapRepair(costReceipt);
            response.setMessage("修复完成：电商行锚段同步执行，专项成本段已提交后台分批执行");
        }
        return response;
    }

    /**
     * 段一：跨租户枚举电商订单行锚映射并推送 WMS 修正。
     *
     * @param dryRun 演练模式
     * @return WMS 修正回执（含 ERP 侧歧义跳过项）
     */
    private EcommerceAnchorRepairRespDto repairEcommerceAnchors(boolean dryRun) {
        List<MigrationEcommerceAnchorRow> rows = dataRepairMapper.selectEcommerceAnchorRows();
        EcommerceAnchorRepairRespDto merged = new EcommerceAnchorRepairRespDto();
        merged.setDryRun(dryRun);
        List<EcommerceAnchorRepairItemReqDto> items = new ArrayList<>();
        for (Map.Entry<String, List<MigrationEcommerceAnchorRow>> entry
                : groupByOrderSkuLine(rows).entrySet()) {
            EcommerceAnchorRepairItemReqDto item = resolveItem(entry.getValue(), merged);
            if (item != null) {
                items.add(item);
            }
        }
        merged.setItemTotal(items.size() + merged.getSkippedCount());
        pushToWmsInChunks(items, dryRun, merged);
        log.info("迁移电商行锚修正段完成，dryRun={}，枚举行={}，下发项={}，ERP侧跳过={}",
                dryRun, rows.size(), items.size(), merged.getSkippedCount());
        return merged;
    }

    /**
     * 按订单 + SKU 行分组（同一 SKU 行可能因多出库单拆出多行）。
     *
     * @param rows 映射行
     * @return 分组结果
     */
    private Map<String, List<MigrationEcommerceAnchorRow>> groupByOrderSkuLine(
            List<MigrationEcommerceAnchorRow> rows) {
        Map<String, List<MigrationEcommerceAnchorRow>> grouped = new LinkedHashMap<>();
        for (MigrationEcommerceAnchorRow row : rows) {
            grouped.computeIfAbsent(row.getOrderId() + ":" + row.getSkuLineId(),
                    key -> new ArrayList<>()).add(row);
        }
        return grouped;
    }

    /**
     * 组内去重裁定：产品行/出库单行解析失败或多值歧义的整组跳过并上报。
     *
     * @param group  同一订单 SKU 行的映射行组
     * @param merged 回执统计
     * @return 修正项；组不可裁定返回 null
     */
    private EcommerceAnchorRepairItemReqDto resolveItem(List<MigrationEcommerceAnchorRow> group,
                                                        EcommerceAnchorRepairRespDto merged) {
        MigrationEcommerceAnchorRow first = group.get(0);
        String tag = first.getOrderCode() + ":" + first.getSkuLineId();
        long productLineCount = group.stream()
                .map(MigrationEcommerceAnchorRow::getProductLineId).filter(Objects::nonNull).distinct().count();
        if (group.stream().anyMatch(row -> row.getProductLineId() == null) || productLineCount != 1) {
            skip(merged, tag + ":订单产品行解析缺失或多值，跳过");
            return null;
        }
        long eckBillCount = group.stream()
                .map(MigrationEcommerceAnchorRow::getEckBillId).filter(Objects::nonNull).distinct().count();
        if (eckBillCount > 1) {
            skip(merged, tag + ":存在多个未删除出库单，跳过待人工裁定");
            return null;
        }
        long eckSkuLineCount = group.stream()
                .map(MigrationEcommerceAnchorRow::getEckSkuLineId).filter(Objects::nonNull).distinct().count();
        if (eckSkuLineCount > 1) {
            skip(merged, tag + ":出库单 SKU 行多值歧义，跳过待人工裁定");
            return null;
        }
        EcommerceAnchorRepairItemReqDto item = new EcommerceAnchorRepairItemReqDto();
        item.setTenantId(first.getTenantId());
        item.setOrgId(first.getOrgId());
        item.setOrderType(first.getOrderType());
        item.setOrderId(first.getOrderId());
        item.setOrderCode(first.getOrderCode());
        item.setSkuLineId(first.getSkuLineId());
        item.setProductLineId(group.get(0).getProductLineId());
        item.setSkuPdId(first.getSkuPdId());
        item.setEckSkuLineId(group.stream()
                .map(MigrationEcommerceAnchorRow::getEckSkuLineId)
                .filter(Objects::nonNull).findFirst().orElse(null));
        return item;
    }

    /**
     * 分批推送 WMS 修正端点并合并回执；单批失败抛出（已修正批次幂等，整段重跑收敛）。
     *
     * @param items  修正项
     * @param dryRun 演练模式
     * @param merged 回执统计
     */
    private void pushToWmsInChunks(List<EcommerceAnchorRepairItemReqDto> items, boolean dryRun,
                                   EcommerceAnchorRepairRespDto merged) {
        for (int from = 0; from < items.size(); from += WMS_CHUNK_SIZE) {
            EcommerceAnchorRepairReqDto request = new EcommerceAnchorRepairReqDto();
            request.setDryRun(dryRun);
            request.setItems(items.subList(from, Math.min(from + WMS_CHUNK_SIZE, items.size())));
            BaseResult<EcommerceAnchorRepairRespDto> result =
                    migrationWmsClient.repairEcommerceAnchors(request);
            if (result == null || !result.isSuccess() || result.getData() == null) {
                throw new ServiceException(new ErrorCodeModel(result == null ? 500 : result.getCode(),
                        result == null ? "WMS电商行锚修正响应为空" : result.getMsg()));
            }
            mergeChunkReceipt(merged, result.getData());
        }
    }

    /**
     * 合并单批 WMS 回执到总回执。
     *
     * @param merged 总回执
     * @param chunk  单批回执
     */
    private void mergeChunkReceipt(EcommerceAnchorRepairRespDto merged, EcommerceAnchorRepairRespDto chunk) {
        merged.setMatchedReservationCount(merged.getMatchedReservationCount()
                + chunk.getMatchedReservationCount());
        merged.setUpdatedReservationCount(merged.getUpdatedReservationCount()
                + chunk.getUpdatedReservationCount());
        merged.setUpdatedAllocationCount(merged.getUpdatedAllocationCount()
                + chunk.getUpdatedAllocationCount());
        merged.setRefreshedReservationCount(merged.getRefreshedReservationCount()
                + chunk.getRefreshedReservationCount());
        merged.setSkippedCount(merged.getSkippedCount() + chunk.getSkippedCount());
        merged.getMessages().addAll(chunk.getMessages());
    }

    /**
     * 记录跳过项。
     *
     * @param merged 回执统计
     * @param message 跳过原因
     */
    private void skip(EcommerceAnchorRepairRespDto merged, String message) {
        merged.setSkippedCount(merged.getSkippedCount() + 1);
        merged.getMessages().add(message);
    }
}
