package com.huake.erp.wms.service;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillUpdateTemplateVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.IBizUpdateTemplateService;
import com.huake.erp.wms.dao.WmsDeclarationEntrustMapper;
import com.huake.erp.wms.entity.WmsDeclarationEntrustBase;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;


/**
 * 报关委托书基础信息表(WmsDeclarationEntrustBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-02
 */

@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.DECLARATION_ENTRUST, dataCode = "documents")
public class WmsDeclarationEntrustService extends ServiceImpl<WmsDeclarationEntrustMapper, WmsDeclarationEntrustBase>
        implements IBizPrintService, IBizUpdateTemplateService {

    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;


    @Override
    public BaseResult<?> updateBillTemplate(BillUpdateTemplateVo billUpdateTemplateVo) {


        WmsDeclarationEntrustBase sheetBase = baseMapper.selectById(billUpdateTemplateVo.getBillId());
        if (ObjectUtil.isNull(sheetBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        sheetBase.setTemplateName(billUpdateTemplateVo.getTemplateName());
        sheetBase.setPrintTemplate(billUpdateTemplateVo.getTemplateId());
        sheetBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        sheetBase.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateById(sheetBase);
        return BaseResult.ofSuccess();
    }

    /**
     * 报关委托书模板打印参数封装
     *
     * @param orderId 业务数据ID
     * @return 打印需要的数据
     */
    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsDeclarationDocumentsDetailResp> detail = declarationDocumentsService.getPrintDetail(orderId);
        if (!detail.isSuccess() || ObjectUtil.isNull(detail.getData())) {
            return null;
        }
        WmsDeclarationDocumentsDetailResp data = detail.getData();
        data.setPrintUserId(data.getBase().getCreateBy());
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
