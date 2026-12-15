package com.huake.erp.fms.service.customs;

import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import com.huake.erp.business.dao.BizImportBatchMapper;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.entity.BizImportBatchRecord;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsItemMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsMatchDetailMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsSalesOrderRelMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 电子报关单导入批次删除服务。
 *
 * @author sunxk
 * @since 2026-09-08
 */
@Service
public class FmsTaxRefundCustomsImportBatchService {
    @Resource
    private FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private FmsTaxRefundCustomsDeclarationMapper declarationMapper;
    @Resource
    private FmsTaxRefundCustomsItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsMatchDetailMapper matchDetailMapper;
    @Resource
    private BizImportBatchMapper importBatchMapper;
    @Resource
    private FmsTaxRefundCustomsRecordService recordService;
    @Resource
    private FmsTaxRefundCustomsRelatedDocumentService relatedDocumentService;
    @Resource
    private FmsTaxRefundCustomsSalesOrderRelMapper salesOrderRelMapper;
    @Resource
    private FmsTaxRefundCustomsDeclarationBatchService declarationBatchService;

    /**
     * 删除一个电子报关单导入批次及其新增业务数据。
     *
     * <p>导入批次主记录与其它单据类型保持一致，只置为删除状态，不做物理删除，保留导入留痕；
     * 批次下的报关单、商品明细和配单关系属于导入产生的业务数据，按子表到主表顺序物理删除。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(BizImportBatch batch, List<BizImportBatchRecord> records,
                            SecurityUserInfo user) {
        List<Long> ids = records == null ? List.of() : records.stream()
                .map(BizImportBatchRecord::getBillId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            importBatchMapper.deleteRecordsByBatchId(batch.getBatchId());
            importBatchMapper.logicalDeleteBatch(batch.getBatchId(), batch.getBillType(),
                    user.getOrgId(), user.getTenantId());
            return;
        }
        if (importBatchMapper.countBillReferencesOutsideBatch(batch.getBatchId(), batch.getBillType(), ids,
                user.getOrgId(), user.getTenantId()) > 0) {
            throw new ServiceException(FmsErrorCode.E70832);
        }
        if (declarationMapper.countReportedByIds(user.getOrgId(), ids) > 0) {
            throw new ServiceException(FmsErrorCode.E70833);
        }
        List<FmsTaxRefundCustomsDeclaration> declarations = declarationMapper.selectByIdsAndOrg(user.getOrgId(), ids);
        declarations.forEach(declaration -> recordService.writeLog(declaration, "IMPORT_BATCH_DELETE",
                declaration.getMatchStatus(), null, null, null, "IMPORT_BATCH_DELETE", user));
        // 按子表到主表的顺序物理删除业务数据，状态审计和导入结果明细不在此范围内，保留追溯证据。
        matchDetailMapper.physicalDeleteByDeclarationIds(user.getOrgId(), user.getTenantId(), ids);
        salesOrderRelMapper.physicalDeleteByDeclarationIds(user.getOrgId(), user.getTenantId(), ids);
        relatedDocumentService.physicalDeleteByDeclarationIds(user.getOrgId(), user.getTenantId(), ids);
        // 已申报（申报状态 > 0）的报关单在上方已被阻断，此处仅为兜底清理退税申报批次关联。
        declarationBatchService.physicalDeleteByDeclarationIds(user.getOrgId(), ids);
        itemMapper.physicalDeleteByDeclarationIds(user.getOrgId(), user.getTenantId(), ids);
        declarationMapper.physicalDeleteByIds(user.getOrgId(), user.getTenantId(), ids);
        filingMaterialTriggerService.syncOnCustomsDeclarationMatched(
                declarations.stream().map(FmsTaxRefundCustomsDeclaration::getCustomsNo).toList());
        // 导入批次主记录只做逻辑删除，与其它单据类型的删除口径一致，批次留痕可追溯。
        importBatchMapper.logicalDeleteBatch(batch.getBatchId(), batch.getBillType(),
                user.getOrgId(), user.getTenantId());
    }
}
