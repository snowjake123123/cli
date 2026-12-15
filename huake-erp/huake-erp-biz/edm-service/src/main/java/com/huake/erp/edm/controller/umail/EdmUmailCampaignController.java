package com.huake.erp.edm.controller.umail;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.service.umail.EdmUmailCampaignGroupMemberService;
import com.huake.erp.edm.service.umail.EdmUmailCampaignService;
import com.huake.erp.edm.service.umail.EdmUmailCampaignTimeZoneService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignCustomerGroupPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignOperateReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignRecipientPageReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignSaveReq;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignFinishedDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignListResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignRecipientPageResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateDetailResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCampaignTemplateResp;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailCustomerGroupDownListVo;
import com.huake.erp.model.edm.vo.umail.resp.EdmUmailFunnelUserResp;
import com.huake.erp.model.system.vo.req.TenantQuotaLogReqVO;
import com.huake.erp.model.system.vo.resp.TenantEmailMarketingQuotaLogPageVO;
import com.huake.erp.system.service.TenantEmailMarketingQuotaService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * UMail营销活动管理控制器
 *
 * @author lwk
 * @since 2025-03-16
 */
@RestController
@Api(tags = "UMail营销活动管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "umail/campaign")
public class EdmUmailCampaignController {

    @Resource
    private EdmUmailCampaignService edmUmailCampaignService;

    @Resource
    private EdmUmailCampaignTimeZoneService edmUmailCampaignTimeZoneService;

    @Resource
    private TenantEmailMarketingQuotaService tenantEmailMarketingQuotaService;

    @Resource
    private EdmUmailCampaignGroupMemberService edmUmailCampaignGroupMemberService;

    @GetMapping("time_zones")
    @ApiOperation(value = "IANA标准时区下拉列表")
    public BaseResult<List<DownListVo>> ianaTimeZones() {
        return BaseResult.ofSuccess(edmUmailCampaignTimeZoneService.getIanaTimeZones());
    }

    @PostMapping("quota/count")
    @ApiOperation(value = "查询当前租户的邮件营销活动额度")
    public BaseResult<Long> getQuotaCount() {
        return BaseResult.ofSuccess(tenantEmailMarketingQuotaService.getCurrentQuota(SecurityUtil.getSimpleUser().getTenantId()));
    }

    @PostMapping("quota/log")
    @ApiOperation(value = "查询当前租户的邮件营销活动额度明细")
    public BaseResult<Page<TenantEmailMarketingQuotaLogPageVO>> getQuotaLog(@RequestBody TenantQuotaLogReqVO reqVo) {
        return BaseResult.ofSuccess(tenantEmailMarketingQuotaService.getLogs(reqVo));
    }

    @PostMapping("page")
    @ApiOperation(value = "分页查询活动列表")
    public BaseResult<EdmUmailCampaignListResp> getPage(@RequestBody EdmUmailCampaignPageReq req) {
        return BaseResult.ofSuccess(edmUmailCampaignService.getPage(req));
    }

    @PostMapping("funnel/createBy")
    @ApiOperation(value = "创建人动态漏斗")
    public BaseResult<Page<EdmUmailFunnelUserResp>> funnelCreateBy(@RequestBody EdmUmailCampaignPageReq req) {
        return BaseResult.ofSuccess(edmUmailCampaignService.funnelCreateBy(req));
    }

    @GetMapping("{id}")
    @ApiOperation(value = "查询活动详情")
    @SysLog(value = "查询活动详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailCampaignDetailResp> getDetail(@PathVariable Long id) {
        return edmUmailCampaignService.getDetail(id);
    }

    @GetMapping("{id}/finished-detail")
    @ApiOperation(value = "查询已结束活动详情")
    @SysLog(value = "查询已结束活动详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailCampaignFinishedDetailResp> getFinishedDetail(@PathVariable Long id) {
        return edmUmailCampaignService.getFinishedDetail(id);
    }

    @PostMapping("insert")
    @ApiOperation(value = "新增活动")
    @SysLog(value = "新增活动", logType = LogEnumType.INSERT)
    public BaseResult<EdmUmailCampaignDetailResp> insert(@Valid @RequestBody EdmUmailCampaignSaveReq req) {
        return edmUmailCampaignService.insertCampaign(req);
    }

    @PostMapping("update")
    @ApiOperation(value = "修改活动")
    @SysLog(value = "修改活动", logType = LogEnumType.UPDATE)
    public BaseResult<EdmUmailCampaignDetailResp> update(@Valid @RequestBody EdmUmailCampaignSaveReq req) {
        return edmUmailCampaignService.updateCampaign(req);
    }

    @PostMapping("delete")
    @ApiOperation(value = "删除活动")
    @SysLog(value = "删除活动", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return edmUmailCampaignService.delete(idList);
    }

    @PostMapping("operate")
    @ApiOperation(value = "启动/暂停/恢复/停止活动")
    @SysLog(value = "操作活动", logType = LogEnumType.UPDATE)
    public BaseResult<Void> operate(@Valid @RequestBody EdmUmailCampaignOperateReq req) {
        return edmUmailCampaignService.operate(req.getId(), req.getOperation());
    }

    @PostMapping("{campaignId}/recipient/page")
    @ApiOperation(value = "发送数弹窗-分页查询收件人")
    public BaseResult<Page<EdmUmailCampaignRecipientPageResp>> getRecipientPage(@PathVariable Long campaignId,
                                                                                @RequestBody EdmUmailCampaignRecipientPageReq req) {
        return edmUmailCampaignService.getRecipientPage(campaignId, req);
    }

    @PostMapping("{campaignId}/test-send")
    @ApiOperation(value = "发送测试邮件")
    @SysLog(value = "发送测试邮件", logType = LogEnumType.UPDATE)
    public BaseResult<Void> testSend(@PathVariable Long campaignId, @RequestBody List<String> testEmails) {
        return edmUmailCampaignService.testSend(campaignId, testEmails);
    }

    @GetMapping("balance")
    @ApiOperation(value = "查询剩余营销数")
    public BaseResult<Long> getBalance() {
        return BaseResult.ofSuccess(tenantEmailMarketingQuotaService.getCurrentQuota(SecurityUtil.getUser()));
    }

    @PostMapping("balance/logs")
    @ApiOperation(value = "余量明细分页查询")
    public BaseResult<Page<TenantEmailMarketingQuotaLogPageVO>> getBalanceLogs(@RequestBody TenantQuotaLogReqVO req) {
        return BaseResult.ofSuccess(tenantEmailMarketingQuotaService.getLogs(req));
    }

    @GetMapping("{campaignId}/template/{templateId}")
    @ApiOperation(value = "查询模板邮件详情")
    @SysLog(value = "查询模板邮件详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailCampaignTemplateDetailResp> getTemplateDetail(
            @PathVariable Long campaignId, @PathVariable Long templateId) {
        return edmUmailCampaignService.getTemplateDetail(campaignId, templateId);
    }

    @PostMapping("customer/group/page")
    @ApiOperation(value = "活动详情-分页查询客群")
    public BaseResult<Page<EdmUmailCustomerGroupDownListVo>> getCampaignGroupPage(@RequestBody EdmUmailCampaignCustomerGroupPageReq req) {
        return BaseResult.ofSuccess(edmUmailCampaignGroupMemberService.getCustomerGroupPage(req));
    }

    @PostMapping("customer/recipient/page")
    @ApiOperation(value = "活动详情-分页查询自定义-客户/线索收件人")
    public BaseResult<Page<EdmUmailCampaignGroupMember>> getCampaignCustomRecipients(@RequestBody EdmUmailCampaignCustomerGroupPageReq req) {
        return BaseResult.ofSuccess(edmUmailCampaignGroupMemberService.getCampaignCustomRecipients(req));
    }

    @PostMapping("customer/recipient/import")
    @ApiOperation(value = "活动详情-分页查询自定义-新增/导入收件人")
    public BaseResult<List<EdmUmailCampaignGroupMember>> getCampaignImportRecipients(@RequestBody EdmUmailCampaignCustomerGroupPageReq req) {
        return BaseResult.ofSuccess(edmUmailCampaignGroupMemberService.getCampaignImportRecipients(req));
    }

    @GetMapping("template/{campaignId}/{templateId}")
    @ApiOperation(value = "查询活动-模板详情")
    @SysLog(value = "查询活动-模板详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmUmailCampaignTemplateResp> getCampaignTemplateDetail(@PathVariable Long campaignId, @PathVariable Long templateId) {
        return edmUmailCampaignService.getCampaignTemplateDetail(campaignId, templateId);
    }
}
