package com.huake.erp.business.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 销售报价单审核触发业务
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-09-08
 */
@Service
public class BizSaleQuotationSheetApproveService {

    @Resource
    private BizSaleQuotationSheetService quotationSheetService;

    /**
     * 审核通过触发业务
     *
     * @param formId 报价单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult pass(Long formId) {
        // 审核通过变更状态
        quotationSheetService.update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                .set(BizSaleQuotationSheetBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizSaleQuotationSheetBase::getQuotationId, formId));
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回触发业务
     *
     * @param formId 报价单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        // 审核驳回变更状态
        quotationSheetService.update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                .set(BizSaleQuotationSheetBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .eq(BizSaleQuotationSheetBase::getQuotationId, formId));
        return PcsBizEventResult.success();
    }

}
