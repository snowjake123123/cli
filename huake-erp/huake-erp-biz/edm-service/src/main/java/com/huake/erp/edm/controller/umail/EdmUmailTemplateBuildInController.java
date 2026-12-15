package com.huake.erp.edm.controller.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.umail.EdmUmailTemplateBuildInService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailTemplatePageReq;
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

/**
 * UMail推荐模板管理
 *
 * @author lwk
 * @since 2025-03-16
 */
@RestController
@Api(tags = "UMail推荐模板管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "umail/build/template")
public class EdmUmailTemplateBuildInController {

    @Resource
    private EdmUmailTemplateBuildInService edmUmailTemplateBuildInService;

    @PostMapping("page")
    @ApiOperation(value = "分页查询推荐模板列表")
    public BaseResult<Page<EdmUmailTemplatePageResp>> getPage(@RequestBody EdmUmailTemplatePageReq req) {
        return BaseResult.ofSuccess(edmUmailTemplateBuildInService.getPage(req));
    }

    @GetMapping("{id}")
    @ApiOperation(value = "查询推荐模板详情")
    @SysLog(value = "查询推荐模板详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailTemplateDetailResp> getDetail(@PathVariable Long id) {
        return edmUmailTemplateBuildInService.getDetail(id);
    }
}
