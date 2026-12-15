package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.fms.dao.FmsCollectionClaimRelateMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 类型 5 收汇凭证重建目标构建器。
 *
 * <p>关联链:票 → 电子报关单 → sales_order_rel → 出口订单 →
 * fms_collection_claim_relate(relatedOrderId=订单ID,sourceOrderType=13 出口订单)→
 * 收款认领单(fms_collection_claim)→ 水单附件 bank_receipt(单值 fileId)。</p>
 *
 * <p>行:一认领单一行(relatedBillType=COLLECTION_CLAIM_FORM,relatedBillId=认领单ID,relatedBillNo=认领单编号);
 * 文件:水单(单值 fileId,可为空=未上传水单);认领单实体未快照水单上传人/时间,置空由编排器兜底。</p>
 *
 * <p><b>口径(默认实现)</b>:认领单关联该票出口订单即建行,水单有则文件、无则空(未上传);
 * "部分到账/部分认领"不做行级区分——单据级粒度,水单上传与否决定该行是否计入进度。</p>
 *
 * <p>来源撬动点(方案 B 下全部无需埋点,重建自动感知):</p>
 * <ul>
 *   <li>认领单水单上传/更换/删除 → 文件对齐增删;</li>
 *   <li>认领单删除 → 行消失 → 既有同步行被对齐删除;</li>
 *   <li>认领换单(relate 增删)→ 行集合变化;</li>
 *   <li>电子报关单匹配/换绑(上游)→ 行集合整体变化。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Service
public class FilingReceiptVoucherTargetBuilder implements FilingMaterialTargetBuilder {

    /** 认领单关联订单类型:13 出口订单(BizSourceBillTypeEnum.EXPORT_ORDER) */
    private static final Integer RELATED_ORDER_TYPE_EXPORT = 13;

    /** 认领表单据类型:34 收款认领单(35 外汇到账单/36 收款单无水单语义,排除) */
    private static final Integer CLAIM_ORDER_TYPE = 34;

    @Resource
    private FilingSalesOrderChainResolver salesOrderChainResolver;
    @Resource
    private FmsCollectionClaimRelateMapper collectionClaimRelateMapper;
    @Resource
    private com.huake.erp.fms.dao.FmsCollectionClaimMapper collectionClaimMapper;
    @Resource
    private com.huake.erp.file.service.SysFileService sysFileService;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.RECEIPT_VOUCHER;
    }

    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        List<Long> orderIds = salesOrderChainResolver.resolveExportOrders(filing).stream()
                .map(BizExportOrderBase::getId)
                .collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> claimIds = collectionClaimRelateMapper.selectList(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                        .in(FmsCollectionClaimRelate::getRelatedOrderId, orderIds)
                        .eq(FmsCollectionClaimRelate::getSourceOrderType, RELATED_ORDER_TYPE_EXPORT))
                .stream()
                .map(FmsCollectionClaimRelate::getOrderId)
                .distinct()
                .collect(Collectors.toList());
        if (claimIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<FmsCollectionClaim> claims = collectionClaimMapper.selectList(new LambdaQueryWrapper<FmsCollectionClaim>()
                .in(FmsCollectionClaim::getOrderId, claimIds)
                // 认领表为三合一(fms_collection_claim:34 收款认领单/35 外汇到账单/36 收款单),仅认领单承载水单
                .eq(FmsCollectionClaim::getOrderType, CLAIM_ORDER_TYPE)
                .eq(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        List<FilingMaterialTarget> targets = new ArrayList<>(claims.size());
        for (FmsCollectionClaim claim : claims) {
            FilingMaterialTarget target = new FilingMaterialTarget();
            target.setMaterialType(FilingMaterialTypeEnum.RECEIPT_VOUCHER.getValue());
            target.setRelatedBillType(BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue());
            target.setRelatedBillId(claim.getOrderId());
            target.setRelatedBillNo(claim.getOrderCode());
            if (claim.getBankReceipt() != null) {
                // 水单单值 fileId,认领单实体无文件名快照,按 fileId 反查文件服务取原始文件名
                com.huake.erp.model.system.entity.SysFile file = sysFileService.getById(claim.getBankReceipt());
                target.addFile(claim.getBankReceipt(), file == null ? null : file.getFileRealName(), null, null);
            }
            targets.add(target);
        }
        return targets;
    }
}
