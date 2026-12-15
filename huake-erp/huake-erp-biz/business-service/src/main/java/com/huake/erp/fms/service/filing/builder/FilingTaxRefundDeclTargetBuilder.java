package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationBatchMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationItemMapper;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationItem;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 类型 8 退税申报表重建目标构建器。
 *
 * <p>关联链:票 → 申报明细(fms_tax_refund_declaration_item.sys_customs_no,去末尾 3 位商品项号
 * 后的 18 位报关单号)→ 申报批次(fms_tax_refund_declaration_batch)→ 批次来源文件 source_file_id
 * ——直接挂票,不依赖电子报关单。</p>
 *
 * <p>行:一批次一行(relatedBillType=TAX_REFUND_DECLARATION,relatedBillId=批次ID,relatedBillNo=批次号);
 * 文件:同一票的多个批次共用一个 sourceFileId 时，只挂在批次号最小的资料行上。
 * 资料行仍按批次保留。</p>
 *
 * <p>覆盖导入、删除批次和手动资料匹配时，按当前有效批次重新确定系统文件的挂载行。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Service
public class FilingTaxRefundDeclTargetBuilder implements FilingMaterialTargetBuilder {

    @Resource
    private FmsTaxRefundDeclarationItemMapper declarationItemMapper;
    @Resource
    private FmsTaxRefundDeclarationBatchMapper declarationBatchMapper;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.REFUND_SUMMARY;
    }

    /** 查询该票全部有效申报批次并生成资料及文件同步目标。 */
    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        List<FmsTaxRefundDeclarationItem> items = declarationItemMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundDeclarationItem>()
                        .eq(FmsTaxRefundDeclarationItem::getOrgId, filing.getOrgId())
                        .eq(FmsTaxRefundDeclarationItem::getSysCustomsNo, filing.getCustomsNo()));
        if (items.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> batchIds = items.stream()
                .map(FmsTaxRefundDeclarationItem::getBatchId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (batchIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<FmsTaxRefundDeclarationBatch> batches = declarationBatchMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundDeclarationBatch>()
                        .eq(FmsTaxRefundDeclarationBatch::getOrgId, filing.getOrgId())
                        .in(FmsTaxRefundDeclarationBatch::getId, batchIds)
                        .orderByAsc(FmsTaxRefundDeclarationBatch::getBatchNo, FmsTaxRefundDeclarationBatch::getId));
        Set<Long> attachedFileIds = new HashSet<>();
        List<FilingMaterialTarget> targets = new ArrayList<>(batches.size());
        for (FmsTaxRefundDeclarationBatch batch : batches) {
            FilingMaterialTarget target = new FilingMaterialTarget();
            target.setMaterialType(FilingMaterialTypeEnum.REFUND_SUMMARY.getValue());
            target.setRelatedBillType(BizSourceBillTypeEnum.TAX_REFUND_DECLARATION.getValue());
            target.setRelatedBillId(batch.getId());
            target.setRelatedBillNo(batch.getBatchNo());
            // 批次级来源与资料行均保留，备案库仅对共享原件的系统引用去重。
            if (JHLongUtil.isNotNullOrZero(batch.getSourceFileId()) && attachedFileIds.add(batch.getSourceFileId())) {
                target.addFile(batch.getSourceFileId(), batch.getSourceFileName(),
                        batch.getCreateBy(), batch.getCreateTime());
            }
            targets.add(target);
        }
        return targets;
    }
}
