package com.huake.erp.edm.controller.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.edm.service.umail.EdmUmailCustomerGroupService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroup;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupMember;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCluePageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupMemberPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerGroupSaveReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerPageByTaskReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCustomerPageReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDownListVo;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupListResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.List;

/**
 * UMail客群管理控制器
 *
 * @author lwk
 * @since 2026-03-17
 */
@RestController
@Api(tags = "UMail客群管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "umail/group")
public class EdmUmailCustomerGroupController {

    @Resource
    private EdmUmailCustomerGroupService edmUmailCustomerGroupService;

    @PostMapping("page")
    @ApiOperation(value = "分页查询客群列表")
    public BaseResult<EdmUmailCustomerGroupListResp> getPage(@RequestBody EdmUmailCustomerGroupPageReq req) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.getPage(req));
    }

    @GetMapping("{id}")
    @ApiOperation(value = "查询客群详情")
    @SysLog(value = "查询客群详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailCustomerGroupDetailResp> getDetail(@PathVariable Long id) {
        return edmUmailCustomerGroupService.getDetail(id);
    }

    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询客群详情（不含成员信息）")
    public BaseResult<EdmUmailCustomerGroup> getDetailNoMember(@PathVariable Long id) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.getDetailNoMember(id));
    }

    @PostMapping("insert")
    @ApiOperation(value = "新增客群")
    @SysLog(value = "新增客群", logType = LogEnumType.INSERT)
    public BaseResult<EdmUmailCustomerGroup> insertGroup(@RequestBody EdmUmailCustomerGroupSaveReq req) {
        return edmUmailCustomerGroupService.insertGroup(req);
    }

    @PostMapping("update")
    @ApiOperation(value = "修改客群")
    @SysLog(value = "修改客群", logType = LogEnumType.UPDATE)
    public BaseResult<EdmUmailCustomerGroup> updateGroup(@RequestBody EdmUmailCustomerGroupSaveReq req) {
        return edmUmailCustomerGroupService.updateGroup(req);
    }

    @PostMapping("delete")
    @ApiOperation(value = "删除客群")
    @SysLog(value = "删除客群", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return edmUmailCustomerGroupService.delete(idList);
    }

    @PostMapping("stat/page/{groupId}/{statType}")
    @ApiOperation(value = "统计弹窗-分页查询", notes = "统计类型：open/click/sub/unsub/exception/campaign")
    public BaseResult<Page<?>> getStatPage(@PathVariable Long groupId, @PathVariable String statType) {
        return edmUmailCustomerGroupService.getStatPage(groupId, statType);
    }

    @PostMapping("import")
    @ApiOperation(value = "导入邮箱")
    @SysLog(value = "导入邮箱", logType = LogEnumType.INSERT)
    public BaseResult<Object> importEmails(@RequestParam("file") MultipartFile file) {
        return edmUmailCustomerGroupService.importEmails(file);
    }

    @PostMapping("share")
    @ApiOperation(value = "共享客群")
    @SysLog(value = "共享客群", logType = LogEnumType.UPDATE)
    public BaseResult<Void> share(@RequestParam Long groupId, @RequestBody List<Long> userIds) {
        return edmUmailCustomerGroupService.share(groupId, userIds);
    }

    @PostMapping("member/page")
    @ApiOperation(value = "详情查询静态客群（客户/线索）列表")
    public BaseResult<Page<EdmUmailCustomerGroupMember>> getMemberPage(@RequestBody EdmUmailCustomerGroupMemberPageReq req) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.getMemberPage(req));
    }

    @PostMapping("member/list")
    @ApiOperation(value = "详情查询静态（新增/导入）列表")
    public BaseResult<List<EdmUmailCustomerGroupMember>> getImportMemberList(@RequestBody EdmUmailCustomerGroupMemberPageReq req) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.getImportMemberList(req));
    }

    @PostMapping("customer/page")
    @ApiOperation(value = "新建客群时-异步查询符合条件的客户档案(返回进度)")
    public BaseResult<ImportProcess> pageFilterCustomers(@RequestBody EdmUmailCustomerPageReq req) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.pageFilterCustomers(req));
    }

    @PostMapping("customer/task/page")
    @ApiOperation(value = "新建客群时-根据任务ID拉取符合条件的客户分页数据")
    public BaseResult<Page<EdmUmailCustomerGroupMember>> pageCustomersByTask(@RequestBody EdmUmailCustomerPageByTaskReq req) {
        return edmUmailCustomerGroupService.pageCustomersByTask(req);
    }

    @PostMapping("clue/page")
    @ApiOperation(value = "新建客群时-分页查询符合条件的线索")
    public BaseResult<Page<EdmUmailCustomerGroupMember>> pageFilterClues(@RequestBody EdmUmailCluePageReq req) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.pageFilterClues(req));
    }

    @PostMapping("funnel/createBy")
    @ApiOperation(value = "提取创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody EdmUmailCustomerGroupPageReq req) {
        return edmUmailCustomerGroupService.funnelCreateBy(req);
    }

    @PostMapping("funnel/updateBy")
    @ApiOperation(value = "提取更新人漏斗")
    public BaseResult<Page<DownListVo>> funnelUpdateBy(@RequestBody EdmUmailCustomerGroupPageReq req) {
        return edmUmailCustomerGroupService.funnelUpdateBy(req);
    }

    @PostMapping("funnel/shareUser")
    @ApiOperation(value = "提取共享用户漏斗")
    public BaseResult<Page<DownListVo>> funnelShareUser(@RequestBody EdmUmailCustomerGroupPageReq req) {
        return edmUmailCustomerGroupService.funnelShareUser(req);
    }

    @PostMapping("campaign/page")
    @ApiOperation(value = "活动新增-分页查询客群")
    public BaseResult<Page<EdmUmailCustomerGroupDownListVo>> getCampaignGroupPage(@RequestBody EdmUmailCustomerGroupPageReq req) {
        return BaseResult.ofSuccess(edmUmailCustomerGroupService.getCampaignGroupPage(req));
    }
}
