package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillLineInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationOwnershipSourceDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationDocumentSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 历史货权归属来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class OwnershipSourceAdapter implements MigrationSourceStageAdapter {

    private static final String STAGE = "OWNERSHIP";
    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;

    /**
     * 按 IBD 主键读取可追溯库存归属候选。
     */
    public List<MigrationOwnershipSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        return mapper.selectOwnershipSources(context.sourceCutoffAt(), lastId,
                limit).stream().map(this::toDto).toList();
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.OWNERSHIP;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        long count = mapper.countOwnershipRawSources(context.sourceCutoffAt());
        result.getCandidateCounts().put("OWNERSHIP_CANDIDATES", count);
        return result;
    }

    /**
     * 校验历史批次准备完成后的货权来源闭合情况。
     *
     * <p>该检查依赖 {@code wms_legacy_batch_detail}，只能在 ERP 历史批次准备完成后执行，
     * 不能作为原始来源 dry-run 的前置条件。</p>
     *
     * @param context 来源扫描上下文
     * @return 准备后货权闭合结果
     */
    public MigrationSourceDryRunResult dryRunPrepared(MigrationSourceScanContext context) {
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        long count = mapper.countOwnershipSources(context.sourceCutoffAt());
        result.getCandidateCounts().put("OWNERSHIP_PREPARED_CANDIDATES", count);
        long mismatch = mapper.countOwnershipSourceMismatch(
                context.sourceCutoffAt());
        if (mismatch > 0) {
            result.getIssues().add(new MigrationDryRunIssue("OWNERSHIP_SOURCE_NOT_CLOSED", STAGE, 2, mismatch,
                    "历史批次准备结果缺少公共/专属、stock_up_type、关联订单或来源数量；修复准备器后重新生成并校验"));
        }
        return result;
    }

    private MigrationOwnershipSourceDto toDto(MigrationDocumentSourceRecord record) {
        MigrationOwnershipSourceDto source = new MigrationOwnershipSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_legacy_batch_detail");
        source.setSourcePrimaryKey(String.valueOf(record.getSourceId()));
        source.setSourceSubKey(record.getSourceLineId() == null ? null : String.valueOf(record.getSourceLineId()));
        source.setSourceEffectiveAt(record.getEffectiveAt());
        source.setInboundIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_ibd_record", record.getIbdId(),
                record.getEffectiveAt()));
        // 归属契约（与 WMS 回放侧 HistoricalOwnershipReplayExecutor 双向守卫约定）：
        // 公共归属一律 ownerBill=null 且 ownershipMarker=PUBLIC；专项归属 ownerBill 非空且
        // ownershipMarker=DEDICATED。禁止用"非 null 全 0 对象"表达公共——回放侧按 null 判定
        // 时无法与真实单据区分，会把公共归属全部错落专项，专项候选对其他出库恒不可用（44360）。
        // owner 四元组判定注意：扫描 SQL 对公共行（无专项编码）输出的 owner_order_type 是
        // related_order_type 列默认值 0（NOT NULL，非 NULL），只有专项锚不上订单才输出 NULL，
        // 因此"是否专项锚定"必须按 >0 判定，按 !=null 判定会把公共行误装全 0 owner 对象。
        // TX-094 口径：专项归属 owner 锚销售/售后订单四元组；来源 SQL 锚不上（旧库跨租户
        // 重号编码/订单已删）时降级为公共归属（ownerBill=null、stock_up_type 归 0 库存备货）——
        // 库存可用、不挂错误承诺主体。禁止回退入库关联单（orderType=11）：那会把 owner 锚成
        // 采购入库单，承诺查询按销售订单匹配恒 INCONSISTENT（44602 复发）。
        // 原抛异常阻断方案经 2104939188825436162 实证不可行：反查落空行数量大且无法自动修复，
        // 阻断会让全链路无法完成；降级保证库存可用性与承诺等式（公共桶恒 NORMAL）双达标。
        MigrationBillInfoDto bill = null;
        if (record.getOwnerOrderType() != null && record.getOwnerOrderType() > 0) {
            bill = new MigrationBillInfoDto();
            bill.setOrderType(record.getOwnerOrderType());
            bill.setOrderId(record.getOwnerOrderId());
            bill.setOrderCode(record.getOwnerOrderCode());
        } else if (record.getOwnershipType() != null && record.getOwnershipType() == 1) {
            // 专项锚不上订单按 TX-094 降级为公共：备货方式同步归 0 库存备货
            record.setStockUpType(0);
        }
        source.setOwnerBill(bill);
        MigrationBillLineInfoDto line = new MigrationBillLineInfoDto();
        line.setLineId(record.getOwnerOrderLineId() == null ? record.getSourceLineId() : record.getOwnerOrderLineId());
        line.setLineKey(line.getLineId() == null ? null : String.valueOf(line.getLineId()));
        line.setPdId(record.getPdId());
        line.setSkuPdId(record.getSkuPdId());
        line.setQuantity(record.getSourceQuantity());
        line.setWarehouseId(record.getWarehouseId());
        line.setPositionId(record.getPositionId());
        source.setOwnerLine(line);
        // marker 由 ownerBill 是否存在唯一推导，禁止回退原始 ownership_type 判定：
        // 降级公共行原始值仍为专项，若按原始值标 DEDICATED 会与 ownerBill=null 自相矛盾
        source.setOwnershipMarker(bill == null ? "PUBLIC" : "DEDICATED");
        source.setSupplySource(record.getSupplySource());
        // 货权记录携带所属系统批次：同一 IBD 拆多批次时，下游按批次与实收行一一配对。
        source.setSystemBatchId(record.getSystemBatchId());
        source.setStockUpType(record.getStockUpType());
        source.setOwnershipDigest(digestService.digest(String.join("|",
                String.valueOf(record.getOwnershipType()), String.valueOf(record.getStockUpType()),
                String.valueOf(record.getSourceQuantity()),
                String.valueOf(record.getRemainingSourceQuantity()))));
        source.setRecordDigest(digestService.digest(source));
        return source;
    }
}

