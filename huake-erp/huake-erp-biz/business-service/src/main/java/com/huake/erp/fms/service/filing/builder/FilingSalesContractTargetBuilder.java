package com.huake.erp.fms.service.filing.builder;

import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/** 按电子报关单关联的销售订单匹配业务合同附件。 */
@Service
public class FilingSalesContractTargetBuilder implements FilingMaterialTargetBuilder {

    @Resource
    private FilingSalesOrderChainResolver salesOrderChainResolver;
    @Resource
    private FilingOrderContractFiles contractFiles;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.SALES_CONTRACT;
    }

    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        List<FilingMaterialTarget> targets = new ArrayList<>();
        for (BizExportOrderBase order : salesOrderChainResolver.resolveExportOrders(filing)) {
            FilingMaterialTarget target = new FilingMaterialTarget();
            target.setMaterialType(materialType().getValue());
            target.setRelatedBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            target.setRelatedBillId(order.getId());
            target.setRelatedBillNo(order.getCode());
            targets.add(target);
        }
        contractFiles.fill(filing, BizSourceBillTypeEnum.EXPORT_ORDER, targets);
        return targets;
    }
}
