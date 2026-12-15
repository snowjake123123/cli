package com.huake.erp.fms.service.customsgoods;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizImportBatchMapper;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.entity.BizImportBatchRecord;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsImportBatchDeleteReqVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportBatchRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsContainerMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsItemMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialFileMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterial;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterialFile;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 货物报关单导入记录服务。
 * <p>
 * 批次类型细分（{@link #BATCH_TYPE_GOODS_IMPORT_BATCH} 等本类常量）：613 批量导入、
 * 614 单一导入、615 原件批次——为导入操作归类，非单据类型（不入 BizSourceBillTypeEnum）。
 * 存储遵循系统统一文件模式：原件关系在 {@code sys_file_related}（objType=204、objId=报关单主键），
 * 批次↔源文件关系 objType=205、objId=批次 ID；原件批次归属由 {@code biz_import_batch_record}
 * （billId=related 行 id）承载。
 * </p>
 * <p>
 * 数据权限：导入记录列表锚定导入人（biz_import_batch.create_by，@DataScope，PRD 数据权限表）；
 * 删除联动（R-07/R-34）：仅删除归属本批次且未被后续批次覆盖的数据，备案库引用阻断（D-29），
 * 并发删除先提交者成功（AC-23）。文件本体留存 sys_file/OSS，仅业务关系行逻辑删除。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsGoodsImportBatchService {

    /**
     * 批次类型：613 货物报关单批量导入（biz_import_batch.bill_type，导入操作归类，非单据类型）
     */
    public static final int BATCH_TYPE_GOODS_IMPORT_BATCH = 613;

    /**
     * 批次类型：614 货物报关单单一导入
     */
    public static final int BATCH_TYPE_GOODS_IMPORT_SINGLE = 614;

    /**
     * 批次类型：615 货物报关单单证导入（原件批次）
     */
    public static final int BATCH_TYPE_GOODS_IMPORT_ORIGINAL = 615;

    /**
     * 三类批次类型 → 展示描述（导入记录页"业务类型"列；不入 BizSourceBillTypeEnum，同上）
     */
    public static final Map<Integer, String> BATCH_TYPE_DESCS = Map.of(
            BATCH_TYPE_GOODS_IMPORT_BATCH, "货物报关单批量导入",
            BATCH_TYPE_GOODS_IMPORT_SINGLE, "货物报关单单一导入",
            BATCH_TYPE_GOODS_IMPORT_ORIGINAL, "货物报关单单证导入");

    /**
     * 资料文件来源：1 用户上传（备案库 D-29 阻断口径——仅手动上传的资料触发阻断）
     */
    private static final Integer FILE_SOURCE_MANUAL = 1;

    /**
     * 本业务的三类批次类型
     */
    private static final List<Integer> CUSTOMS_BATCH_TYPES = List.of(
            BATCH_TYPE_GOODS_IMPORT_BATCH,
            BATCH_TYPE_GOODS_IMPORT_SINGLE,
            BATCH_TYPE_GOODS_IMPORT_ORIGINAL);

    @Resource
    private BizImportBatchMapper bizImportBatchMapper;
    @Resource
    private com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService materialTriggerService;
    @Resource
    private FmsTaxRefundCustomsGoodsDeclarationMapper declarationMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsContainerMapper containerMapper;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private FmsTaxRefundFilingMaterialFileMapper filingMaterialFileMapper;
    @Resource
    private FmsTaxRefundFilingMaterialMapper filingMaterialMapper;
    @Resource
    private FmsTaxRefundFilingService filingService;
    @Resource
    private com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService operationLogService;

    /**
     * 写入导入批次与 record 明细（公共方法，批量/单一/原件三类导入统一调用）。
     * <p>
     * 批次<b>无条件写入</b>——全剔除/全跳过的导入也留痕展示（导入记录弹框可见，bill_count=0）：
     * bill_count=<b>实际导入成功的数据量</b>（对齐全系统公共批次服务口径：其它模块亦存成功写入数；
     * 定稿导入记录展示「导入数据量」直接读该列，提交总数/失败数不落库——失败明细已在校验阶段逐行警示）。
     * record 明细仅登记<b>成功写入的数据行</b>（billId：批量/单一=报关单主键、原件=sys_file_related 行 id），
     * 作为删除导入记录时圈定数据范围的依据（R-07）。
     * </p>
     *
     * @param billType 批次类型（本类 BATCH_TYPE_* 常量：613 批量/614 单一/615 原件）
     * @param batchId  批次 ID（调用方生成）
     * @param batchNo  批次编号（调用方生成）
     * @param billIds  成功写入的数据行 id 集合（record 明细；空集合则不写明细；bill_count=集合大小）
     * @return 批次 ID（供操作记录/进度展示使用）
     */
    public Long saveImportBatchAndRecords(Integer billType, long batchId, String batchNo,
                                          List<Long> billIds, SecurityUserInfo user, Date now) {
        BizImportBatch batch = new BizImportBatch();
        batch.setBatchId(batchId);
        batch.setBatchNo(batchNo);
        batch.setBillType(billType);
        batch.setBillCount(CollUtil.size(billIds));
        batch.setDeleteFlag(Boolean.FALSE);
        batch.setCreateBy(user.getUserId());
        batch.setCreateByName(user.getRealName());
        batch.setCreateTime(now);
        batch.setTenantId(user.getTenantId());
        batch.setOrgId(user.getOrgId());
        bizImportBatchMapper.insert(batch);
        if (CollUtil.isNotEmpty(billIds)) {
            List<BizImportBatchRecord> records = new ArrayList<>(billIds.size());
            for (Long billId : billIds) {
                BizImportBatchRecord record = new BizImportBatchRecord();
                record.setRecordId(IdWorker.getId());
                record.setBatchId(batchId);
                record.setBillId(billId);
                records.add(record);
            }
            bizImportBatchMapper.saveBatchRecord(records);
        }
        return batchId;
    }

    /**
     * 导入记录分页查询（展示全部批次，含已删除批次——deleted=true 标记，删除留痕可查；
     * 锚定导入人走 @DataScope 角色数据权限）。
     *
     * <p>导入数据量=实际导入成功的数据量：批量导入=成功导入的行数，
     * 单一导入=成功导入的excel数量，原件导入=成功导入的原件数（biz_import_batch.bill_count）。</p>
     *
     * @param req 分页参数（pageNum/pageSize，缺省取 PageVO 默认值）
     * @return 导入记录分页（batchNo、billType、importCount、deleted、createByName、createTime）
     */
    public Page<FmsTaxRefundCustomsGoodsImportBatchRespVo> batchPage(PageVO req) {
        Page<BizImportBatch> page = bizImportBatchMapper.selectTaxRefundCustomsGoodsBatchPage(
                new Page<>(req.getPageNum(), req.getPageSize()), CUSTOMS_BATCH_TYPES, SecurityUtil.getSimpleUser().getOrgId(), new PermissionParamVo());
        Page<FmsTaxRefundCustomsGoodsImportBatchRespVo> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(b -> {
            FmsTaxRefundCustomsGoodsImportBatchRespVo vo = new FmsTaxRefundCustomsGoodsImportBatchRespVo();
            vo.setBatchId(b.getBatchId());
            vo.setBatchNo(b.getBatchNo());
            vo.setBillType(BATCH_TYPE_DESCS.get(b.getBillType()));
            vo.setImportCount(b.getBillCount());
            vo.setDeleted(Boolean.TRUE.equals(b.getDeleteFlag()));
            vo.setCreateByName(b.getCreateByName());
            vo.setCreateTime(b.getCreateTime());
            return vo;
        }).collect(java.util.stream.Collectors.toList()));
        return result;
    }

    /**
     * 批量删除导入批次（R-07/R-34，二次确认由前端）：
     * <ul>
     *   <li>前置校验：任一批次不存在（或非本业务批次类型）→ 抛异常，整体不删；</li>
     *   <li>批量/单一批次（613/614）：record 圈定票 → 备案库引用阻断校验 → 票归属本批次（未被覆盖）→ 删票
     *       （表头+商品+集装箱+原件 related）；已被后续批次覆盖 → 跳过并计入 skippedCount（AC-36）；</li>
     *   <li>备案库引用阻断（D-29/AC-20）：本次要删除的票（归属本批次、未被覆盖）中任一票在备案库有任一
     *       【手动上传】资料文件 → 该批次不可删除，批次号列入 blockedBatches，记录保留；</li>
     *   <li>原件批次（615）：record 圈定 related 行 → 票未被后续批量批次覆盖 → 清空原件关系（票保留，AC-22）；</li>
     *   <li>并发删除（AC-23）：删除数据前先抢占批次（delete_flag 0→1，带 where delete_flag=0），
     *       抢占失败=他人已先提交，批次号计入 alreadyDeletedBatches。</li>
     * </ul>
     * 文件本体留存 sys_file/OSS，仅业务关系行逻辑删除。
     *
     * @param req 删除条件（batchIds）
     * @return 删除结果（deletedCount=删除数据条数、skippedCount=被覆盖跳过条数、deletedBatchCount=成功删除批次数、
     *         blockedBatches、alreadyDeletedBatches）
     */
    @Transactional(rollbackFor = Exception.class)
    public FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo batchDelete(FmsTaxRefundCustomsGoodsImportBatchDeleteReqVo req) {
        FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo resp = new FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo();
        resp.setDeletedCount(0);
        resp.setDeletedBatchCount(0);
        resp.setSkippedCount(0);
        resp.setBlockedBatches(new ArrayList<>());
        resp.setAlreadyDeletedBatches(new ArrayList<>());
        if (CollUtil.isEmpty(req.getBatchIds())) {
            return resp;
        }
        // 前置校验（去重保序）：任一批次不存在或类型不属于本业务 → 整体不删，直接报错
        Map<Long, BizImportBatch> batchMap = new java.util.LinkedHashMap<>();
        for (Long batchId : new java.util.LinkedHashSet<>(req.getBatchIds())) {
            BizImportBatch batch = bizImportBatchMapper.selectById(batchId);
            if (batch == null || batch.getBillType() == null || !CUSTOMS_BATCH_TYPES.contains(batch.getBillType())) {
                throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_RECORD_DELETE_NOT_FOUND);
            }
            batchMap.put(batchId, batch);
        }
        for (BizImportBatch batch : batchMap.values()) {
            // 并发删除（AC-23）：已被他人删除的批次，后提交方收到「记录已删除」提示
            if (Boolean.TRUE.equals(batch.getDeleteFlag())) {
                resp.getAlreadyDeletedBatches().add(batch.getBatchNo());
                continue;
            }
            List<BizImportBatchRecord> records =
                    bizImportBatchMapper.selectRecordListByBatchIds(List.of(batch.getBatchId()));
            List<Long> billIds = records.stream()
                    .map(BizImportBatchRecord::getBillId).collect(java.util.stream.Collectors.toList());
            if (CollUtil.isEmpty(billIds)) {
                tryMarkBatchDeleted(batch, resp);
                continue;
            }
            if (BATCH_TYPE_GOODS_IMPORT_ORIGINAL == batch.getBillType()) {
                deleteOriginalBatch(batch, billIds, resp);
            } else {
                deleteBillBatch(batch, billIds, resp);
            }
        }
        return resp;
    }

    /**
     * 删除批量/单一批次：备案库引用阻断 → 抢占批次 → 逐票判断归属 → 删票及原件 / 跳过被覆盖票。
     */
    private void deleteBillBatch(BizImportBatch batch, List<Long> billIds, FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo resp) {
        List<FmsTaxRefundCustomsGoodsDeclaration> declarations =
                declarationMapper.selectBatchIds(billIds).stream()
                        .filter(Objects::nonNull).collect(java.util.stream.Collectors.toList());
        // 备案库引用阻断（D-29/AC-20，PRD v1.6 口径）：本次真正要删除的票（归属本批次、未被覆盖）中，
        // 任一票在备案库【手动上传】过资料（任一资料类型 file_source=1）→ 整批不可删除；
        // 已被后续批次覆盖的票本次不删，不参与阻断校验；来源同步副本（file_source=2，源自本票导入挂载）
        // 不阻断——票删除后由备案库联动清理同步引用
        List<String> customsNos = declarations.stream()
                .filter(d -> batch.getBatchId().equals(d.getBatchId()))
                .map(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo)
                .filter(cn -> cn != null && !cn.isEmpty())
                .collect(java.util.stream.Collectors.toList());
        if (!customsNos.isEmpty()) {
            List<Long> activeMaterialIds = filingMaterialMapper.selectList(
                            new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                                    .select(FmsTaxRefundFilingMaterial::getId)
                                    .eq(FmsTaxRefundFilingMaterial::getOrgId, batch.getOrgId())
                                    .in(FmsTaxRefundFilingMaterial::getCustomsNo, customsNos))
                    .stream().map(FmsTaxRefundFilingMaterial::getId).toList();
            if (!activeMaterialIds.isEmpty() && filingMaterialFileMapper.exists(
                    new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                            .eq(FmsTaxRefundFilingMaterialFile::getOrgId, batch.getOrgId())
                            .in(FmsTaxRefundFilingMaterialFile::getMaterialId, activeMaterialIds)
                            .eq(FmsTaxRefundFilingMaterialFile::getFileSource, FILE_SOURCE_MANUAL))) {
                // 记录保留（不计入 skippedCount：阻断≠被覆盖跳过）
                resp.getBlockedBatches().add(batch.getBatchNo());
                return;
            }
        }
        // 抢占批次（AC-23）：阻断校验通过后才标记删除，失败=他人已先提交
        if (!tryMarkBatchDeleted(batch, resp)) {
            return;
        }
        int deletedRows = 0;
        List<String> deletedCustomsNos = new ArrayList<>();
        for (FmsTaxRefundCustomsGoodsDeclaration declaration : declarations) {
            // 未覆盖判断（AC-36）：票归属本批次才删，已被后续批次覆盖的跳过
            if (!batch.getBatchId().equals(declaration.getBatchId())) {
                resp.setSkippedCount(resp.getSkippedCount() + 1);
                continue;
            }
            deleteDeclarationRow(declaration);
            deletedCustomsNos.add(declaration.getCustomsNo());
            deletedRows++;
        }
        resp.setDeletedCount(resp.getDeletedCount() + deletedRows);
        filingService.refreshRegistrationAfterSourceDeleted(deletedCustomsNos, batch.getOrgId());
        // 操作记录埋点（R-27 类型 6/8：货物报关单列表/单一文件删除，数量=本批次删除票数，按批次类型分派；无删除不记）
        if (deletedRows > 0) {
            operationLogService.record(
                    BATCH_TYPE_GOODS_IMPORT_SINGLE == batch.getBillType()
                            ? TaxRefundOperationTypeEnum.GOODS_SINGLE_FILE_DELETE
                            : TaxRefundOperationTypeEnum.GOODS_LIST_FILE_DELETE,
                    deletedRows);
        }
    }

    /**
     * 删除原件批次：抢占批次 → record 圈定 related 行 → 票未被后续批量批次覆盖 → 清空原件关系（票保留，AC-22）。
     */
    private void deleteOriginalBatch(BizImportBatch batch, List<Long> relatedIds, FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo resp) {
        // 抢占批次（AC-23）：先于清空原件，失败=他人已先提交
        if (!tryMarkBatchDeleted(batch, resp)) {
            return;
        }
        int deletedRows = 0;
        java.util.Set<Long> affectedDeclarationIds = new java.util.LinkedHashSet<>();
        for (Long relatedId : relatedIds) {
            SysFileRelated related = sysFileRelatedService.getFileRelatedById(relatedId);
            if (related == null || related.getObjId() == null) {
                // related 行已被物理删除（无数据可清）→ 不处理、不计跳过
                continue;
            }
            FmsTaxRefundCustomsGoodsDeclaration declaration = declarationMapper.selectById(related.getObjId());
            if (declaration == null) {
                // 票已不存在（无数据可清）→ 不处理、不计跳过
                continue;
            }
            // 票被后续批量批次覆盖（票归属批次的创建时间晚于本原件批次）→ 原件不清空（AC-22）
            BizImportBatch currentBillBatch = declaration.getBatchId() == null
                    ? null : bizImportBatchMapper.selectById(declaration.getBatchId());
            if (currentBillBatch != null && currentBillBatch.getCreateTime() != null
                    && batch.getCreateTime() != null
                    && currentBillBatch.getCreateTime().after(batch.getCreateTime())) {
                resp.setSkippedCount(resp.getSkippedCount() + 1);
                continue;
            }
            sysFileRelatedService.deleteRelatedByIds(List.of(relatedId));
            affectedDeclarationIds.add(declaration.getId());
            deletedRows++;
        }
        resp.setDeletedCount(resp.getDeletedCount() + deletedRows);
        // ── 删除侧触发点（8 类资料同步）：原件挂载清空 → 类型 4 文件变化，按受影响票逐票重建对齐
        materialTriggerService.syncDocuments(FilingMaterialTypeEnum.CUSTOMS_ORIGINAL,
                affectedDeclarationIds, batch.getOrgId());
        // 操作记录埋点（R-27 类型 10：货物报关单原件删除，数量=本批次清空原件份数；无清空不记）
        if (deletedRows > 0) {
            operationLogService.record(TaxRefundOperationTypeEnum.GOODS_ORIGINAL_DELETE, deletedRows);
        }
    }

    /**
     * 删除单票（表头/商品行/集装箱【物理删除】——业务口径：票数据直接清除，数据源头在单一窗口可重导；
     * 导入批次保留逻辑删（"是否删除"留痕）；单证原件 related 关系行本就物理删（表无软删列），
     * 文件本体留存 sys_file/OSS 不受影响；备案登记随后按剩余来源重算；
     * 物理删后同号可直接插入新活跃行，无唯一键冲突，无需清残骸）。
     */
    private void deleteDeclarationRow(FmsTaxRefundCustomsGoodsDeclaration declaration) {
        declarationMapper.physicalBatchDelete(List.of(declaration.getId()));
        itemMapper.physicalDeleteByDeclarationIds(List.of(declaration.getId()));
        containerMapper.physicalDeleteByDeclarationIds(List.of(declaration.getId()));
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(
                List.of(declaration.getId()), FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType());
    }

    /**
     * 抢占批次（AC-23 并发删除）：delete_flag 0→1 且带 where delete_flag=0，先提交者成功。
     * <p>必须在删除数据之前调用：抢占成功=本事务取得删除权（计 1 个成功删除批次，后续异常由事务整体回滚）；
     * 影响行数为 0=他人已先提交，批次号计入 alreadyDeletedBatches，本批次不再处理。</p>
     *
     * @return true=抢占成功
     */
    private boolean tryMarkBatchDeleted(BizImportBatch batch, FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo resp) {
        int updated = bizImportBatchMapper.update(null, new LambdaUpdateWrapper<BizImportBatch>()
                .set(BizImportBatch::getDeleteFlag, Boolean.TRUE)
                .eq(BizImportBatch::getBatchId, batch.getBatchId())
                .eq(BizImportBatch::getDeleteFlag, Boolean.FALSE));
        if (updated > 0) {
            resp.setDeletedBatchCount(resp.getDeletedBatchCount() + 1);
            return true;
        }
        resp.getAlreadyDeletedBatches().add(batch.getBatchNo());
        return false;
    }
}
