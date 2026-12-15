package com.huake.erp.edm.controller.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.umail.EdmUmailDomainService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailDomainPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailDomainSaveReq;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * UMail域名管理控制器
 *
 * @author lwk
 * @since 2025-03-16
 */
@RestController
@Api(tags = "UMail域名管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "umail/domain")
public class EdmUmailDomainController {

    @Resource
    private EdmUmailDomainService edmUmailDomainService;

    @PostMapping("page")
    @ApiOperation(value = "分页查询域名列表")
    public BaseResult<Page<EdmUmailDomain>> getPage(@RequestBody EdmUmailDomainPageReq req) {
        return BaseResult.ofSuccess(edmUmailDomainService.getPage(req));
    }

    @PostMapping("insert")
    @ApiOperation(value = "新增域名")
    @SysLog(value = "新增域名", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody EdmUmailDomainSaveReq req) {
        return edmUmailDomainService.insertDomain(req);
    }

    @PostMapping("verify/{id}")
    @ApiOperation(value = "验证域名")
    @SysLog(value = "验证域名", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> verify(@PathVariable Long id) {
        return edmUmailDomainService.verify(id);
    }

    @PostMapping("setting/{id}")
    @ApiOperation(value = "配置域名")
    @SysLog(value = "配置域名", logType = LogEnumType.UPDATE)
    public BaseResult<String> setting(@PathVariable Long id) {
        return edmUmailDomainService.setting(id);
    }

    @PostMapping("delete")
    @ApiOperation(value = "删除域名")
    @SysLog(value = "删除域名", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return edmUmailDomainService.delete(idList);
    }

    @PostMapping("list")
    @ApiOperation(value = "查询域名列表")
    public BaseResult<List<EdmUmailDomain>> getList(@RequestBody EdmUmailDomainPageReq req) {
        return BaseResult.ofSuccess(edmUmailDomainService.getList(req));
    }
}
