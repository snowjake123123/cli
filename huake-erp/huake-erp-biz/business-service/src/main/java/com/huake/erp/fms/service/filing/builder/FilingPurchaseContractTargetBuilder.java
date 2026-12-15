package com.huake.erp.fms.service.filing.builder;

import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.vo.resp.CustomsAllocationRowRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsMatchDetailMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 按电子报关单配单明细中的采购订单匹配业务合同附件。 */
@Service
public class FilingPurchaseContractTargetBuilder implements FilingMaterialTargetBuilder {

    @Resource
    private FilingSalesOrderChainResolver salesOrderChainResolver;
    @Resource
    private FmsTaxRefundCustomsMatchDetailMapper matchDetailMapper;
    @Resource
    private FilingOrderContractFiles contractFiles;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.PURCHASE_CONTRACT;
    }

    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        FmsTaxRefundCustomsDeclaration declaration = salesOrderChainResolver.resolveDeclaration(filing);
        if (declaration == null) {
            return List.of();
        }

        List<FilingMaterialTarget> targets = new ArrayList<>();
        Set<Long> purchaseOrderIds = new HashSet<>();
        List<CustomsAllocationRowRespVo> rows = matchDetailMapper.selectByDeclarationId(filing.getOrgId(), declaration.getId());
        for (CustomsAllocationRowRespVo row : rows) {
            Long purchaseOrderId = row.getPurchaseOrderId();
            if (row.getSalesOrderId() == null || purchaseOrderId == null || !purchaseOrderIds.add(purchaseOrderId)) {
                continue;
            }
            FilingMaterialTarget target = new FilingMaterialTarget();
            target.setMaterialType(materialType().getValue());
            target.setRelatedBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            target.setRelatedBillId(purchaseOrderId);
            target.setRelatedBillNo(row.getPurchaseOrderNo());
            targets.add(target);
        }
        contractFiles.fill(filing, BizSourceBillTypeEnum.PURCHASE_ORDER, targets);
        return targets;
    }
}
