package com.huake.erp.wms.service;


import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillUpdateTemplateVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.IBizUpdateTemplateService;
import com.huake.erp.wms.dao.WmsDeclarationElementsMapper;
import com.huake.erp.wms.entity.WmsDeclarationElementsBase;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;


/**
 * 申报要素基础信息表(WmsDeclarationElementsBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-03
 */
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.DECLARATION_ELEMENTS, dataCode = "documents")
public class WmsDeclarationElementsService
        extends ServiceImpl<WmsDeclarationElementsMapper, WmsDeclarationElementsBase> implements IBizPrintService, IBizUpdateTemplateService {

    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;


    @Override
    public BaseResult<?> updateBillTemplate(BillUpdateTemplateVo billUpdateTemplateVo) {

        WmsDeclarationElementsBase sheetBase = baseMapper.selectById(billUpdateTemplateVo.getBillId());
        if (ObjectUtil.isNull(sheetBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        sheetBase.setTemplateName(billUpdateTemplateVo.getTemplateName());
        sheetBase.setPrintTemplate(billUpdateTemplateVo.getTemplateId());
        baseMapper.updateById(sheetBase);
        return BaseResult.ofSuccess();
    }


    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsDeclarationDocumentsDetailResp> detail = declarationDocumentsService.getPrintDetail(orderId);
        if (!detail.isSuccess() || ObjectUtil.isNull(detail.getData())) {
            return null;
        }
        WmsDeclarationDocumentsDetailResp data = detail.getData();
        data.setPrintUserId(data.getBase().getCreateBy());
        List<WmsDeclarationDocumentPdSettingInfo> pdSettings = data.getSettings();
        if (CollectionUtils.isNotEmpty(pdSettings)) {
            List<WmsDeclarationDocumentPdSettingInfo> finalPdSettings = new ArrayList<>();
            pdSettings.forEach(obj -> {
                obj.getSettingInfos().forEach(settingInfo -> {
                    WmsDeclarationDocumentPdSettingInfo orderGenerate = new WmsDeclarationDocumentPdSettingInfo();
                    orderGenerate.setPdCnName(settingInfo.getSettingName());
                    orderGenerate.setPdCnNameContent(settingInfo.getSettingDesc());
                    finalPdSettings.add(orderGenerate);
                });
            });
            data.setSettings(finalPdSettings);
        }

        //修改报关合同打印状态及打印次数
        declarationDocumentsService.submitPrintTimes(data.getBase());
        return data;
    }

    /**
     * 检查模板是否被应用
     *
     * @param templateId 模板数据
     * @return 是否被引用
     */
    public Boolean checkTemplateUse(Long templateId) {
        Integer countNumber = baseMapper.checkTemplateUse(templateId);
        if (countNumber > 0) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }


}
