package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.ContractTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysContract;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.system.dao.SysContractMapper;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 按订单身份查业务合同，并在原订单资料行上挂接合同附件。 */
@Component
public class FilingOrderContractFiles {

    @Resource
    private SysContractMapper contractMapper;
    @Resource
    private SysFileRelatedService fileRelatedService;

    void fill(FmsTaxRefundFiling filing, BizSourceBillTypeEnum billType, List<FilingMaterialTarget> targets) {
        if (targets.isEmpty()) {
            return;
        }
        List<Long> billIds = targets.stream().map(FilingMaterialTarget::getRelatedBillId).collect(Collectors.toList());
        List<SysContract> contracts = contractMapper.selectList(new LambdaQueryWrapper<SysContract>()
                .eq(SysContract::getTenantId, filing.getTenantId())
                .eq(SysContract::getOrgId, filing.getOrgId())
                .eq(SysContract::getContractType, ContractTypeEnum.BUSINESS.getValue())
                .eq(SysContract::getBillType, billType.getValue())
                .in(SysContract::getBillId, billIds));
        Map<Long, List<SysContract>> contractsByOrder = contracts.stream()
                .collect(Collectors.groupingBy(SysContract::getBillId));
        Map<Long, List<SysFileRelated>> contractFiles = loadFiles(filing,
                contracts.stream().map(SysContract::getContractId).collect(Collectors.toList()));
        for (FilingMaterialTarget target : targets) {
            for (SysContract contract : contractsByOrder.getOrDefault(target.getRelatedBillId(), List.of())) {
                addFiles(target, contractFiles.getOrDefault(contract.getContractId(), List.of()));
            }
        }
    }

    private Map<Long, List<SysFileRelated>> loadFiles(FmsTaxRefundFiling filing, List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return fileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                        .eq(SysFileRelated::getTenantId, filing.getTenantId())
                        .eq(SysFileRelated::getOrgId, filing.getOrgId())
                        .eq(SysFileRelated::getObjType, FileObjTypeEnum.CONTRACT_BUSINESS.getObjType())
                        .in(SysFileRelated::getObjId, ids))
                .stream().collect(Collectors.groupingBy(SysFileRelated::getObjId));
    }

    private void addFiles(FilingMaterialTarget target, List<SysFileRelated> files) {
        for (SysFileRelated file : files) {
            target.addFile(file);
        }
    }
}
