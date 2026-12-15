package com.huake.erp.common.service;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.SysPrintTemplateDeleteVo;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.service.IPrintTemplateCheckService;
import com.huake.erp.wms.service.WmsBoxingOrderService;
import com.huake.erp.wms.service.WmsCommercialInvoiceService;
import com.huake.erp.wms.service.WmsDeclarationContractService;
import com.huake.erp.wms.service.WmsDeclarationElementsService;
import com.huake.erp.wms.service.WmsDeclarationEntrustService;
import com.huake.erp.wms.service.WmsDeclarationOrderService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@Service
public class PrintTemplateCheckService implements IPrintTemplateCheckService {

    @Resource
    SysRuleBillService sysRuleBillService;

    @Resource
    WmsDeclarationContractService wmsDeclarationContractService;

    @Resource
    WmsDeclarationOrderService wmsDeclarationOrderService;

    @Resource
    WmsCommercialInvoiceService wmsCommercialInvoiceService;

    @Resource
    WmsBoxingOrderService wmsBoxingOrderService;

    @Resource
    WmsDeclarationEntrustService wmsDeclarationEntrustService;

    @Resource
    WmsDeclarationElementsService wmsDeclarationElementsService;

    /**
     * 根据模板id检查是否被引用
     *
     * @param deleteVoList 需要检查的模板id和billId集合
     * @return 是否可以被操作
     */
    public Boolean checkTemplateByIds(List<SysPrintTemplateDeleteVo> deleteVoList) {
        Boolean isTrue = Boolean.TRUE;
        for (SysPrintTemplateDeleteVo vo : deleteVoList) {
            BaseResult<SysRuleBill> baseResult = sysRuleBillService.getSysRuleBill(vo.getBillId());
            isTrue = canUpdate(vo.getTemplateId(), baseResult.getData().getBillCode());
            if (!isTrue) {
                return isTrue;
            }
        }
        return isTrue;
    }

    /**
     * 检查是否有应用
     *
     * @param templateId 打印模板id
     * @param billCode   单据code
     * @return 是否可以编辑
     */
    private Boolean canUpdate(Long templateId, String billCode) {
        if (StringUtils.equals(SysRuleBillCodeEnum.DECLARATION_CONTRACT.getCode(), billCode)) {
            //报关合同
            return wmsDeclarationContractService.checkTemplateUse(templateId);
        }
        if (StringUtils.equals(SysRuleBillCodeEnum.DECLARATION_ORDER.getCode(), billCode)) {
            //报关单
            return wmsDeclarationOrderService.checkTemplateUse(templateId);
        }
        if (StringUtils.equals(SysRuleBillCodeEnum.COMMERCIAL_INVOICE.getCode(), billCode)) {
            //商业发票
            return wmsCommercialInvoiceService.checkTemplateUse(templateId);
        }
        if (StringUtils.equals(SysRuleBillCodeEnum.BOXING_ORDER.getCode(), billCode)) {
            //装箱单
            return wmsBoxingOrderService.checkTemplateUse(templateId);
        }
        if (StringUtils.equals(SysRuleBillCodeEnum.DECLARATION_ENTRUST.getCode(), billCode)) {
            //报关委托书
            return wmsDeclarationEntrustService.checkTemplateUse(templateId);
        }
        if (StringUtils.equals(SysRuleBillCodeEnum.DECLARATION_ELEMENTS.getCode(), billCode)) {
            //申报要素
            return wmsDeclarationElementsService.checkTemplateUse(templateId);
        }
        return Boolean.TRUE;
    }
}
