package com.huake.erp.wecom.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wecom.service.WecomIntegrationService;
import com.huake.erp.wecom.vo.req.ExternalCustomerArchivePageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerCandidateReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerDetailReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPrimaryContactPageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPrimaryCustomerContactPageReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerPrimaryRelationReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationCreateReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationListReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationPromptReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationRemoveReqVo;
import com.huake.erp.wecom.vo.req.ExternalCustomerRematchReqVo;
import com.huake.erp.wecom.vo.req.OwnershipSyncReqVo;
import com.huake.erp.wecom.vo.req.WecomArchiveActiveContactReqVo;
import com.huake.erp.wecom.vo.req.WecomBpArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.req.WecomCustomerArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.resp.ArchiveCandidateRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerArchiveContactRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationGroupRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationPromptRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveActiveContactRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveCategoryRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedCustomerArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedOtherArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomCustomerArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomOtherArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomPrimaryAssociatedArchiveContactRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 企微客户管理接口。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "external-customers")
@Api(tags = "企微客户管理")
public class WecomExternalCustomersController {

    @Resource
    private WecomIntegrationService wecomIntegrationService;

    @PostMapping("page")
    @ApiOperation("分页查询企微客户")
    public BaseResult<Page<ExternalCustomerRespVo>> pageExternalCustomers(@Valid @RequestBody ExternalCustomerPageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageExternalCustomers(req));
    }

    @PostMapping("detail")
    @ApiOperation("查询企微客户详情")
    public BaseResult<ExternalCustomerRespVo> getExternalCustomer(@Valid @RequestBody ExternalCustomerDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getExternalCustomer(req.getOrgBindId(), req.getExternalCustomerId()));
    }

    @PostMapping("match-candidates")
    @ApiOperation("实时查询ERP客户、供货商等匹配候选")
    public BaseResult<List<ArchiveCandidateRespVo>> getMatchCandidates(@Valid @RequestBody ExternalCustomerCandidateReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getMatchCandidates(req.getOrgBindId(), req.getExternalCustomerId()));
    }

    @PostMapping("relations")
    @ApiOperation("按档案类型查询企微客户与ERP档案关联")
    public BaseResult<ExternalCustomerRelationGroupRespVo> getExternalCustomerRelations(@Valid @RequestBody ExternalCustomerRelationListReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getExternalCustomerRelations(req.getOrgBindId(), req.getExternalCustomerId(), req.getArchiveType()));
    }

    @PostMapping("associated-archives/customer")
    @ApiOperation("查询企微客户关联的ERP客户档案概览")
    public BaseResult<WecomAssociatedCustomerArchiveRespVo> getAssociatedCustomerArchive(@Valid @RequestBody ExternalCustomerDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getAssociatedCustomerArchive(req.getOrgBindId(), req.getExternalCustomerId()));
    }

    @PostMapping("associated-archives/supplier")
    @ApiOperation("查询企微客户关联的ERP供货商档案概览")
    public BaseResult<WecomAssociatedOtherArchiveRespVo> getAssociatedSupplierArchive(@Valid @RequestBody ExternalCustomerDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getAssociatedOtherArchive(req.getOrgBindId(), req.getExternalCustomerId(), "SUPPLIER"));
    }

    @PostMapping("associated-archives/carrier")
    @ApiOperation("查询企微客户关联的ERP承运商档案概览")
    public BaseResult<WecomAssociatedOtherArchiveRespVo> getAssociatedCarrierArchive(@Valid @RequestBody ExternalCustomerDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getAssociatedOtherArchive(req.getOrgBindId(), req.getExternalCustomerId(), "CARRIER"));
    }

    @PostMapping("associated-archives/provider")
    @ApiOperation("查询企微客户关联的ERP服务商档案概览")
    public BaseResult<WecomAssociatedOtherArchiveRespVo> getAssociatedProviderArchive(@Valid @RequestBody ExternalCustomerDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getAssociatedOtherArchive(req.getOrgBindId(), req.getExternalCustomerId(), "PROVIDER"));
    }

    @PostMapping("associated-archives/customer/page")
    @ApiOperation("分页查询企微客户可关联的ERP客户档案")
    public BaseResult<Page<WecomCustomerArchivePageRespVo>> pageCustomerArchives(@Valid @RequestBody ExternalCustomerArchivePageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageCustomerArchives(req));
    }

    @PostMapping("associated-archives/supplier/page")
    @ApiOperation("分页查询企微客户可关联的ERP供货商档案")
    public BaseResult<Page<WecomOtherArchivePageRespVo>> pageSupplierArchives(@Valid @RequestBody ExternalCustomerArchivePageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchives(req, "SUPPLIER"));
    }

    @PostMapping("associated-archives/carrier/page")
    @ApiOperation("分页查询企微客户可关联的ERP承运商档案")
    public BaseResult<Page<WecomOtherArchivePageRespVo>> pageCarrierArchives(@Valid @RequestBody ExternalCustomerArchivePageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchives(req, "CARRIER"));
    }

    @PostMapping("associated-archives/provider/page")
    @ApiOperation("分页查询企微客户可关联的ERP服务商档案")
    public BaseResult<Page<WecomOtherArchivePageRespVo>> pageProviderArchives(@Valid @RequestBody ExternalCustomerArchivePageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchives(req, "PROVIDER"));
    }

    @PostMapping("associated-archives/customer/funnel/user")
    @ApiOperation("查询企微客户可关联ERP客户档案动态分管人漏斗")
    public BaseResult<Page<SysUser>> pageCustomerArchiveUserFunnel(@Valid @RequestBody WecomCustomerArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageCustomerArchiveUserFunnel(req));
    }

    @PostMapping("associated-archives/customer/funnel/dept")
    @ApiOperation("查询企微客户可关联ERP客户档案动态部门漏斗")
    public BaseResult<Page<SysDept>> pageCustomerArchiveDeptFunnel(@Valid @RequestBody WecomCustomerArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageCustomerArchiveDeptFunnel(req));
    }

    @PostMapping("associated-archives/supplier/funnel/changeUser")
    @ApiOperation("查询企微客户可关联ERP供货商档案动态分管人漏斗")
    public BaseResult<Page<SysUser>> pageSupplierArchiveChangeUserFunnel(@Valid @RequestBody WecomBpArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchiveChangeUserFunnel(req, "SUPPLIER"));
    }

    @PostMapping("associated-archives/supplier/funnel/category")
    @ApiOperation("查询企微客户可关联ERP供货商档案动态分类漏斗")
    public BaseResult<Page<WecomArchiveCategoryRespVo>> pageSupplierArchiveCategoryFunnel(@Valid @RequestBody WecomBpArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchiveCategoryFunnel(req, "SUPPLIER"));
    }

    @PostMapping("associated-archives/carrier/funnel/changeUser")
    @ApiOperation("查询企微客户可关联ERP承运商档案动态分管人漏斗")
    public BaseResult<Page<SysUser>> pageCarrierArchiveChangeUserFunnel(@Valid @RequestBody WecomBpArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchiveChangeUserFunnel(req, "CARRIER"));
    }

    @PostMapping("associated-archives/carrier/funnel/category")
    @ApiOperation("查询企微客户可关联ERP承运商档案动态分类漏斗")
    public BaseResult<Page<WecomArchiveCategoryRespVo>> pageCarrierArchiveCategoryFunnel(@Valid @RequestBody WecomBpArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchiveCategoryFunnel(req, "CARRIER"));
    }

    @PostMapping("associated-archives/provider/funnel/changeUser")
    @ApiOperation("查询企微客户可关联ERP服务商档案动态分管人漏斗")
    public BaseResult<Page<SysUser>> pageProviderArchiveChangeUserFunnel(@Valid @RequestBody WecomBpArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchiveChangeUserFunnel(req, "PROVIDER"));
    }

    @PostMapping("associated-archives/provider/funnel/category")
    @ApiOperation("查询企微客户可关联ERP服务商档案动态分类漏斗")
    public BaseResult<Page<WecomArchiveCategoryRespVo>> pageProviderArchiveCategoryFunnel(@Valid @RequestBody WecomBpArchiveFunnelReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageOtherArchiveCategoryFunnel(req, "PROVIDER"));
    }

    @PostMapping("relations/primary-contacts/page")
    @ApiOperation("分页查询企微客户主关联档案联系人")
    public BaseResult<Page<ExternalCustomerArchiveContactRespVo>> pageExternalCustomerPrimaryContacts(@Valid @RequestBody ExternalCustomerPrimaryContactPageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageExternalCustomerPrimaryContacts(req));
    }

    @PostMapping("associated-archives/customer/contacts/page")
    @ApiOperation("分页查询企微客户主关联ERP客户档案联系人")
    public BaseResult<Page<WecomPrimaryAssociatedArchiveContactRespVo>>
    pagePrimaryAssociatedCustomerContacts(@Valid @RequestBody ExternalCustomerPrimaryCustomerContactPageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pagePrimaryAssociatedCustomerContacts(req));
    }

    @PostMapping("relations/contact/page")
    @ApiOperation("分页查询企微客户对应ERP档案联系人")
    public BaseResult<Page<WecomArchiveActiveContactRespVo>> pageArchiveActiveContacts(@Valid @RequestBody WecomArchiveActiveContactReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageArchiveActiveContacts(req));
    }

    @PostMapping("relations/create")
    @ApiOperation("手工关联企微客户与ERP档案联系人")
    @SysLog(value = "关联企微客户ERP档案", logType = LogEnumType.INSERT)
    public BaseResult<ExternalCustomerRelationRespVo> associateExternalCustomer(@Valid @RequestBody ExternalCustomerRelationCreateReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.associateExternalCustomer(req.getOrgBindId(), req.getExternalCustomerId(), req));
    }

    @PostMapping("relations/prompt")
    @ApiOperation("实时查询企微客户档案关联操作确认提示")
    public BaseResult<ExternalCustomerRelationPromptRespVo> getExternalCustomerRelationPrompt(@Valid @RequestBody ExternalCustomerRelationPromptReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getExternalCustomerRelationPrompt(req));
    }

    @PostMapping("relations/remove")
    @ApiOperation("解除企微客户ERP档案关联")
    @SysLog(value = "解除企微客户ERP档案关联", logType = LogEnumType.UPDATE)
    public BaseResult<Void> removeExternalCustomerRelation(@Valid @RequestBody ExternalCustomerRelationRemoveReqVo req) {
        wecomIntegrationService.removeExternalCustomerRelation(req.getOrgBindId(), req.getExternalCustomerId(), req.getRelationId());
        return BaseResult.ofSuccess();
    }

    @PostMapping("relations/primary")
    @ApiOperation("设置企微客户对应档案类型的主关联")
    @SysLog(value = "设置企微客户档案主关联", logType = LogEnumType.UPDATE)
    public BaseResult<Void> setExternalCustomerPrimaryRelation(@Valid @RequestBody ExternalCustomerPrimaryRelationReqVo req) {
        wecomIntegrationService.setExternalCustomerPrimaryRelation(req.getOrgBindId(), req.getExternalCustomerId(), req.getRelationId());
        return BaseResult.ofSuccess();
    }

    @PostMapping("relations/primary/cancel")
    @ApiOperation("取消企微客户对应档案类型的主关联")
    @SysLog(value = "取消企微客户档案主关联", logType = LogEnumType.UPDATE)
    public BaseResult<Void> cancelExternalCustomerPrimaryRelation(@Valid @RequestBody ExternalCustomerPrimaryRelationReqVo req) {
        wecomIntegrationService.cancelExternalCustomerPrimaryRelation(
                req.getOrgBindId(), req.getExternalCustomerId(),
                req.getRelationId());
        return BaseResult.ofSuccess();
    }

    @PostMapping("relations/rematch")
    @ApiOperation("按企微备注手机号重新匹配四类ERP档案")
    @SysLog(value = "重新匹配企微客户档案", logType = LogEnumType.UPDATE)
    public BaseResult<List<ExternalCustomerRelationRespVo>> rematchExternalCustomer(@Valid @RequestBody ExternalCustomerRematchReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.rematchExternalCustomer(req.getOrgBindId(), req.getExternalCustomerId()));
    }

    @PostMapping("ownership-sync")
    @ApiOperation("将企微跟进人同步为ERP档案分管人")
    @SysLog(value = "同步企微客户分管人", logType = LogEnumType.UPDATE)
    public BaseResult<Void> syncOwnership(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                          @Valid @RequestBody OwnershipSyncReqVo req) {
        wecomIntegrationService.syncOwnership(req.getOrgBindId(), req.getExternalCustomerId(), req, idempotencyKey);
        return BaseResult.ofSuccess();
    }

}
