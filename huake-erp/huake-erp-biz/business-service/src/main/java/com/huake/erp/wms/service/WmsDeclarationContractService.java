package com.huake.erp.wms.service;


import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillUpdateTemplateVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.IBizUpdateTemplateService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.wms.dao.WmsDeclarationContractMapper;
import com.huake.erp.wms.entity.WmsDeclarationContractBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;


/**
 * 报关合同基础信息表(WmsDeclarationContractBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.DECLARATION_CONTRACT, dataCode = "documents")
public class WmsDeclarationContractService
        extends ServiceImpl<WmsDeclarationContractMapper, WmsDeclarationContractBase> implements IBizPrintService, IBizUpdateTemplateService {

    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsDeclarationDocumentsBase detail = declarationDocumentsService.getBaseMapper().selectById(orderId);
        if (ObjectUtil.isNull(detail)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setCollectionAccountId(null);
        vo.setOrderCode(detail.getDocumentCode());
        return vo;
    }

    /**
     * 报关合同英文模板打印参数封装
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

    @Override
    public BaseResult<?> updateBillTemplate(BillUpdateTemplateVo billUpdateTemplateVo) {


        WmsDeclarationContractBase sheetBase = baseMapper.selectById(billUpdateTemplateVo.getBillId());
        if (ObjectUtil.isNull(sheetBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        sheetBase.setTemplateName(billUpdateTemplateVo.getTemplateName());
        sheetBase.setPrintTemplate(billUpdateTemplateVo.getTemplateId());
        baseMapper.updateById(sheetBase);
        return BaseResult.ofSuccess();
    }

    /**
     * 检查模板是否被应用
     *
     * @param templateId 模板数据
     * @return 是否被引用
     */
    public Boolean checkTemplateUse(Long templateId) {
        int countNumber = baseMapper.checkTemplateUse(templateId);
        if (countNumber > 0) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    /**
     * 导出报检委托书
     *
     * @return 导入结果
     */
    public BaseResult<Object> export(HttpServletResponse response) throws IOException {
        ExcelUtil.setMetaDataAndFileName(response, "proxyInspectionLetterExcel");
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/proxyInspectionLetterExcel.xlsx");
        ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();
        ExcelUtil.close(excelWriter, response);
        return BaseResult.ofSuccess();
    }
}

