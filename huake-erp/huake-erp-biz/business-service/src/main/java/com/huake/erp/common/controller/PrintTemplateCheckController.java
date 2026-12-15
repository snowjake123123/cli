package com.huake.erp.common.controller;

import com.google.common.collect.Lists;
import com.huake.erp.business.util.UpdateTemplateContext;
import com.huake.erp.common.service.PrintTemplateCheckService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillUpdateTemplateVo;
import com.huake.erp.model.system.vo.req.SysPrintTemplateDeleteVo;
import com.huake.erp.user.service.IBizUpdateTemplateService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author alan
 * @since 2024-05-11
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "print/check")
@Api(tags = "模板检查Controller")
public class PrintTemplateCheckController {
    @Resource
    UpdateTemplateContext updateTemplateContext;

    @Resource
    PrintTemplateCheckService printTemplateCheckService;

    /**
     * 检查模板是否被引用
     *
     * @param templateId 模板ID
     * @return 导入进度信息
     */
    @GetMapping("/{templateId}/{billId}")
    @ApiOperation(value = "检查模板是否可以修改 true：可以， false：不可以")
    public BaseResult<Boolean> checkTemplate(@PathVariable("templateId") Long templateId, @PathVariable("billId") Long billId) {
        SysPrintTemplateDeleteVo vo = new SysPrintTemplateDeleteVo();
        vo.setTemplateId(templateId);
        vo.setBillId(billId);
        return BaseResult.ofSuccess(printTemplateCheckService.checkTemplateByIds(Lists.newArrayList(vo)));

    }


    @PostMapping("/bill/template/update")
    @ApiOperation(value = "修改根据修改单据类型不同，修改打印模板")
    public BaseResult<Boolean> updateBillTemplate(@RequestBody BillUpdateTemplateVo billUpdateTemplateVo) {
        //获得表单类型
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(billUpdateTemplateVo.getBillType());
        // 获取数据源接口
        IBizUpdateTemplateService updateTemplateService = updateTemplateContext.getBizInterface(
                billTypeEnum.getValue(), billTypeEnum.getValue());
        // 调用接口获取数据
        updateTemplateService.updateBillTemplate(billUpdateTemplateVo);
        return BaseResult.ofSuccess();
    }
}
