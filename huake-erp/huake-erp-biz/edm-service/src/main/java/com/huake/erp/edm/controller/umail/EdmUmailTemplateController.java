package com.huake.erp.edm.controller.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.umail.EdmUmailTemplateService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplate;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplateSaveReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplateDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailTemplatePageResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * UMail模板管理控制器
 *
 * @author lwk
 * @since 2025-03-16
 */
@RestController
@Api(tags = "UMail模板管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "umail/template")
public class EdmUmailTemplateController {

    @Resource
    private EdmUmailTemplateService edmUmailTemplateService;

    @PostMapping("page")
    @ApiOperation(value = "分页查询模板列表")
    public BaseResult<Page<EdmUmailTemplatePageResp>> getPage(@RequestBody EdmUmailTemplatePageReq req) {
        return BaseResult.ofSuccess(edmUmailTemplateService.getPage(req));
    }

    @GetMapping("{id}")
    @ApiOperation(value = "查询模板详情")
    @SysLog(value = "查询模板详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailTemplateDetailResp> getDetail(@PathVariable Long id) {
        return edmUmailTemplateService.getDetail(id);
    }

    @PostMapping("insert")
    @ApiOperation(value = "新增模板")
    @SysLog(value = "新增模板", logType = LogEnumType.INSERT)
    public BaseResult<EdmUmailTemplate> insert(@RequestBody EdmUmailTemplateSaveReq req) {
        return edmUmailTemplateService.insertTemplate(req);
    }

    @PostMapping("update")
    @ApiOperation(value = "修改模板")
    @SysLog(value = "修改模板", logType = LogEnumType.UPDATE)
    public BaseResult<EdmUmailTemplate> update(@RequestBody EdmUmailTemplateSaveReq req) {
        return edmUmailTemplateService.updateTemplate(req);
    }

    @PostMapping("delete")
    @ApiOperation(value = "删除模板")
    @SysLog(value = "删除模板", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return edmUmailTemplateService.delete(idList);
    }

    @PostMapping("copy/{id}")
    @ApiOperation(value = "复制模板")
    @SysLog(value = "复制模板", logType = LogEnumType.INSERT)
    public BaseResult<EdmUmailTemplate> copy(@PathVariable Long id) {
        return edmUmailTemplateService.copy(id);
    }
}
