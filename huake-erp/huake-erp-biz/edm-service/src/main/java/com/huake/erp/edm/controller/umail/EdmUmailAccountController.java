package com.huake.erp.edm.controller.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.umail.EdmUmailAccountService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailAccount;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailAccountPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailAccountSaveReq;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * UMail账号管理控制器
 *
 * @author lwk
 * @since 2025-03-16
 */
@RestController
@Api(tags = "UMail账号管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "umail/account")
public class EdmUmailAccountController {

    @Resource
    private EdmUmailAccountService edmUmailAccountService;

    @PostMapping("page")
    @ApiOperation(value = "分页查询账号列表")
    public BaseResult<Page<EdmUmailAccount>> getPage(@RequestBody EdmUmailAccountPageReq req) {
        return BaseResult.ofSuccess(edmUmailAccountService.getPage(req));
    }

    @PostMapping("insert")
    @ApiOperation(value = "新增账号")
    @SysLog(value = "新增账号", logType = LogEnumType.INSERT)
    public BaseResult<EdmUmailAccount> insert(@Valid @RequestBody EdmUmailAccountSaveReq req) {
        return edmUmailAccountService.insertAccount(req);
    }

    @PostMapping("update")
    @ApiOperation(value = "修改账号")
    @SysLog(value = "修改账号", logType = LogEnumType.UPDATE)
    public BaseResult<EdmUmailAccount> update(@Valid @RequestBody EdmUmailAccountSaveReq req) {
        return edmUmailAccountService.updateAccount(req);
    }

    @PostMapping("delete")
    @ApiOperation(value = "删除账号")
    @SysLog(value = "删除账号", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return edmUmailAccountService.delete(idList);
    }

    @PostMapping("list")
    @ApiOperation(value = "查询账号列表")
    public BaseResult<List<EdmUmailAccount>> getList(@RequestBody EdmUmailAccountPageReq req) {
        return BaseResult.ofSuccess(edmUmailAccountService.getList(req));
    }
}
