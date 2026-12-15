package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerBaseTwoService;
import com.huake.erp.crm.service.CrmFollowupQueryService;
import com.huake.erp.crm.service.CrmFollowupRunService;
import com.huake.erp.crm.service.CrmMailSyncService;
import com.huake.erp.crm.service.CrmRebeeDataImportService;
import com.huake.erp.crm.service.CustomerBaseOrderService;
import com.huake.erp.crm.service.es.CrmFollowupEsProjectionService;
import com.huake.erp.crm.vo.req.CrmAvailableChargeUserVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmMailSyncTaskReqVo;
import com.huake.erp.crm.vo.req.CrmPrivateOpenCustomerPageReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerBasePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseRecyclePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerHandoverVo;
import com.huake.erp.crm.vo.req.CrmCustomerModifyFieldVo;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.crm.vo.req.CrmDelVo;
import com.huake.erp.crm.vo.req.CrmFollowupReasonRecordsPageReqVo;
import com.huake.erp.crm.vo.req.CrmFollowupReasonsReqVo;
import com.huake.erp.crm.vo.req.CrmFollowupRunReqVo;
import com.huake.erp.crm.vo.req.CrmHistoryMailDataReqVo;
import com.huake.erp.crm.vo.req.CrmReleaseReqVo;
import com.huake.erp.crm.vo.req.CustomerOrderExternalReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.crm.vo.resp.CrmFollowupReasonRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSourceRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmMailSyncTaskVo;
import com.huake.erp.crm.vo.resp.CrmPaymentAccountVo;
import com.huake.erp.crm.vo.resp.CustomerOrderExternalRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.DeleteReqVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;
import java.util.Objects;

/**
 * 客户基本信息控制器
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/base")
@Api(tags = "基本信息管理")
public class CrmCustomerBaseController {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmFollowupQueryService crmFollowupQueryService;
    @Resource
    private CrmFollowupRunService crmFollowupRunService;
    @Resource
    private CrmFollowupEsProjectionService followupEsProjectionService;
    @Resource
    private CustomerBaseOrderService customerBaseOrderService;
    @Resource
    private CrmRebeeDataImportService rebeeDataImportService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmMailSyncService crmMailSyncService;

    /**
     * 客户列表同步邮件任务提交
     *
     * <p>按当前列表查询条件命中的全部客户或已勾选客户，异步同步客户联系人邮箱与历史邮件的关联关系。</p>
     *
     * @param reqVo 提交参数
     * @return 任务信息（含预估完成时长）
     */
    @ApiOperation("客户列表同步邮件任务提交")
    @PostMapping("/syncMailRelation/task")
    public BaseResult<CrmMailSyncTaskVo> submitSyncMailRelationTask(@RequestBody CrmMailSyncTaskReqVo reqVo) {
        return crmMailSyncService.submitSyncTask(reqVo);
    }

    /**
     * 查询当前组织最近一次同步邮件任务
     *
     * @param scene 列表场景：private 私海客户列表，open 公海客户列表
     * @return 任务信息
     */
    @ApiOperation("查询同步邮件任务")
    @PostMapping("/syncMailRelation/task/status")
    public BaseResult<CrmMailSyncTaskVo> getSyncMailRelationTask(@RequestParam("scene") String scene) {
        return crmMailSyncService.getSyncTask(scene);
    }

    @PostMapping("/import")
    @SysLog(value = "睿贝客户导入", logType = LogEnumType.INSERT)
    @ApiOperation("睿贝客户导入")
    @CacheEvict(cacheNames = "crm", allEntries = true)
    public BaseResult<Object> rebeeImport(@RequestParam("file") MultipartFile file) {
        return rebeeDataImportService.excelImport(file);
    }

    /**
     * 客户分页信息查询
     *
     * @param crmCustomerBasePageSel 客户分页信息查询条件
     * @return 客户分页的信息
     */
    @ApiOperation("客户分页数据查询")
    @PostMapping({"/page", "follow/up/page", "unsettled/page",
            "closed/page", "importance/page",
            "team/page", "team/follow/up/page", "team/unsettled/page",
            "team/closed/page", "team/importance/page",
            "whole/page", "whole/follow/up/page", "whole/unsettled/page",
            "whole/closed/page", "whole/importance/page"})
    public BaseResult<Page<CrmCustomerListVo>> page(@RequestBody CrmCustomerBasePageSelVo crmCustomerBasePageSel) {
        return crmCustomerBaseService.pageCrmCustomerBase(crmCustomerBasePageSel, false);
    }

    /**
     * 客户动态权限增加
     *
     * @param crmCustomerBasePageSelVo 客户分页信息查询条件
     * @return 客户分页的信息
     */
    @ApiOperation("用户列表动态权限增加")
    @PostMapping({"dynamic/page", "dynamic/unsettled/page",
            "dynamic/closed/page", "dynamic/importance/page", "/dynamic/new/page",
            "/dynamic/supervise/page"})
    public BaseResult<Page<CrmCustomerListVo>> dynamicDataPage(
            @RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseService.dynamicDataPage(crmCustomerBasePageSelVo);
    }

    /**
     * 按客户编码执行待跟进检查，并按配置实际执行到期释放。
     *
     * @param request 客户编码，不限制登录人员或组织
     * @return 是否执行成功
     */
    @ApiOperation("按客户编码重算待跟进并执行到期释放")
    @PostMapping("/follow/up/run")
    @IgnoreAuth
    public BaseResult<Boolean> runFollowup(@RequestBody CrmFollowupRunReqVo request) {
        return crmFollowupRunService.run(request);
    }

    /**
     * 将已提交的待跟进数据同步到指定客户的 ES 文档。
     *
     * @param request 当前组织的客户编码
     * @return 同步结果，成功后可重新查询待跟进列表
     */
    @ApiOperation("同步单个客户的待跟进数据到 ES")
    @SysLog(value = "同步单个客户的待跟进数据到 ES", logType = LogEnumType.UPDATE)
    @PostMapping("/follow/up/es/refresh")
    public BaseResult<Void> refreshFollowupEs(@Valid @RequestBody CrmFollowupRunReqVo request) {
        // 1. 在登录组织内定位客户，并沿用客户详情权限。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long customerId = crmCustomerBaseService.getCustomerIdByCode(simpleUser.getOrgId(), request.getCustomerCode());
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }
        BaseResult<CrmCustomerVo> permission = crmCustomerBaseService.detailPermissionCheck(customerId, null, null);
        if (!permission.isSuccess()) {
            return BaseResult.ofFailWithArgs(permission.errorCode(), permission.getArgs());
        }

        // 2. 读取数据库当前数据，更新 ES 后即可查询。
        followupEsProjectionService.refreshCustomer(simpleUser.getTenantId(), simpleUser.getOrgId(), customerId);
        return BaseResult.ofSuccess();
    }

    /**
     * 查询客户当前可见的待跟进原因分组。
     *
     * @param request 客户与查询范围
     * @return 原因分组及对应人员摘要
     */
    @ApiOperation("查询客户待跟进原因分组")
    @PostMapping("/follow/up/reasons")
    public BaseResult<List<CrmFollowupReasonRespVo>> followupReasons(
            @Validated @RequestBody CrmFollowupReasonsReqVo request) {
        return crmFollowupQueryService.reasons(request);
    }

    /**
     * 分页查询客户某类待跟进原因来源记录。
     *
     * @param request 客户、原因和分页范围
     * @return 当前用户可见的来源记录分页
     */
    @ApiOperation("分页查询客户待跟进原因记录")
    @PostMapping("/follow/up/reason/records/page")
    public BaseResult<Page<CrmFollowupSourceRecordRespVo>> followupReasonRecordsPage(
            @Validated @RequestBody CrmFollowupReasonRecordsPageReqVo request) {
        return crmFollowupQueryService.recordsPage(request);
    }

    /**
     * 查询个人或团队待跟进客户。未选择单项原因时查询全部待跟进原因。
     *
     * @param request 待跟进客户查询条件
     * @return 当前权限下的待跟进客户分页
     */
    @ApiOperation("待跟进客户分页查询")
    @PostMapping("dynamic/follow/up/page")
    public BaseResult<Page<CrmCustomerListVo>> dynamicFollowupPage(@RequestBody CrmCustomerBaseDynamicDataPageSelVo request) {
        request.setFollowedUp(true);
        return crmCustomerBaseService.dynamicDataPage(request);
    }

    /**
     * 私海团队客户与当前用户可见公海客户合并分页查询。
     *
     * @param pageSelVo 查询条件
     * @return 合并后的客户分页数据
     */
    @ApiOperation("私海团队客户与可见公海客户合并查询")
    @PostMapping("private-open/page")
    public BaseResult<Page<CrmCustomerListVo>> privateAndOpenPage(
            @RequestBody CrmPrivateOpenCustomerPageReqVo pageSelVo) {
        return crmCustomerBaseService.privateAndOpenPage(pageSelVo);
    }

    /**
     * 客户分页信息查询
     *
     * @param crmCustomerBasePageSel 客户分页信息查询条件
     * @return 客户分页的信息
     */
    @ApiOperation("客户分页数据查询")
    @PostMapping("report/page")
    public BaseResult<Page<CrmCustomerListVo>> report(@RequestBody CrmCustomerBasePageSelVo crmCustomerBasePageSel) {
        crmCustomerBasePageSel.setType(2);
        return crmCustomerBaseService.pageCrmCustomerBase(crmCustomerBasePageSel, true);
    }

    /**
     * 销售订单/其他订单获取客户团队信息数据
     */
    @ApiOperation("销售订单/其他订单获取客户团队信息数据")
    @PostMapping("/external/order/page")
    public BaseResult<Page<CustomerOrderExternalRespVo>> externalOrderPage(
            @RequestBody CustomerOrderExternalReqVo customerOrderExternalReqVo) {
        return Objects.isNull(customerOrderExternalReqVo.getCustomerQueryType()) ?
                customerBaseOrderService.externalOrderPage(customerOrderExternalReqVo) :
                customerBaseOrderService.clueCustomerPage(customerOrderExternalReqVo);
    }

    @ApiOperation("校验客户是否存在私海权限范围内")
    @GetMapping("/private/permission/{customerId}")
    public BaseResult<IResultCode> checkCustomerPermission(@PathVariable Long customerId,
                                                          @RequestParam(required = false) Integer type) {
        return customerBaseOrderService.checkCustomerCtrPermission(customerId, type);
    }

    /**
     * 新增客户信息
     *
     * @param upsertVo 客户信息
     * @return 新增客户信息的个数
     */
    @ApiOperation("新增客户基础信息")
    @PostMapping("insert")
    @SysLog(value = "新增客户基础信息", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CrmCustomerUpsertVo upsertVo) {
        return crmCustomerBaseService.insert(upsertVo);
    }

    /**
     * 根据id获取客户信息
     *
     * @param id 客户id
     * @return 客户信息
     */
    @ApiOperation("根据客户id获取客户信息")
    @GetMapping({"/detail/{id}"})
    public BaseResult<CrmCustomerVo> getDetailById(@PathVariable("id") Long id) {
        return crmCustomerBaseService.getDetailById(id);
    }

    /**
     * 根据id获取客户信息
     *
     * @param id 客户id
     * @return 客户信息
     */
    @ApiOperation("根据客户id获取客户基本信息信息")
    @GetMapping({"/{id}"})
    public BaseResult<CrmCustomerVo> getBaseById(@PathVariable("id") Long id) {
        return crmCustomerBaseService.getBaseById(id);
    }

    /**
     * 根据id获取客户付款信息
     *
     * @param customerId 客户id
     * @return 客户信息
     */
    @ApiOperation("根据客户id获取客户付款信息")
    @GetMapping({"paymentInfo/{customerId}"})
    public BaseResult<CrmPaymentAccountVo> getPaymentInfoById(@PathVariable Long customerId) {
        return crmCustomerBaseService.getPaymentInfoById(customerId);
    }
    /**
     * 根据客户id获取客户基础信息
     *
     * @param id 客户id
     * @return 客户基础信息
     */
    @ApiOperation("根据客户id获取客户基础信息")
    @GetMapping("/base/{id}")
    public BaseResult<CrmCustomerBase> getOrderBaseById(@PathVariable("id") Long id) {
        return crmCustomerBaseTwoService.getOrderBaseById(id);
    }

    /**
     * 更新客户信息
     *
     * @param upsertVo 需要更新的客户信息
     * @return 更新的数量
     */
    @ApiOperation("更新客户信息")
    @PostMapping("update")
    @SysLog(value = "更新客户信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated @RequestBody CrmCustomerUpsertVo upsertVo) {
        CrmEditDataVo editDataVo = upsertVo.getCrmEditDataVo();
        editDataVo.setCountryPair(KeyValuePair.of(upsertVo.getCrmCustomerDetail().getCountryId(),
                upsertVo.getCrmCustomerDetail().getCountryName()));
        editDataVo.setCollectionTermsPair(KeyValuePair.of(upsertVo.getCrmCustomerDetail().getCollectionTerms(), editDataVo.getCollectionTerms()));
        editDataVo.setCustomerTypePair(KeyValuePair.of(upsertVo.getCrmCustomerBase().getCustomerType(), editDataVo.getCustomerTypeName()));
        editDataVo.setCertificatesTypePair(KeyValuePair.of(upsertVo.getCrmCustomerDetail().getCertificatesType(), editDataVo.getCertificatesType()));
        editDataVo.setBusinessTypePair(KeyValuePair.of(upsertVo.getCrmCustomerBase().getBusinessType(), editDataVo.getBusinessTypeName()));
        editDataVo.setTraceStatusPair(KeyValuePair.of(upsertVo.getCrmCustomerBase().getTraceStatus(), editDataVo.getTraceStatusName()));
        editDataVo.setDealStatusPair(KeyValuePair.of(upsertVo.getCrmCustomerBase().getDealStatus(), editDataVo.getDealStatus()));
        return crmCustomerBaseService.update(upsertVo, editDataVo, false);
    }

    /**
     * 更新客户部分信息
     *
     * @param upsertVo 需要更新客户部分信息
     * @return 更新的数量
     */
    @ApiOperation("更新客户部分信息")
    @PostMapping("update/part")
    @SysLog(value = "更新客户部分信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updatePart(@Validated @RequestBody CrmCustomerUpsertVo upsertVo) {
        return crmCustomerBaseService.update(upsertVo, upsertVo.getCrmEditDataVo(), true);
    }

    @ApiOperation("释放客户权限校验")
    @PostMapping("release/check")
    public BaseResult<Object> releaseCheck(@RequestBody List<Long> customerIds) {
        return crmCustomerBaseTwoService.releaseCheck(customerIds);
    }

    /**
     * 释放客户
     *
     * @param crmReleaseReqVo 客户释放对象
     * @return 更新的数量
     */
    @PostMapping({"release", "/follow/up/release", "/unsettled/release", "/closed/release",
            "/importance/release",
            "/team/release", "/team/follow/up/release", "/team/unsettled/release", "/team/closed/release",
            "/team/importance/release",
            "/whole/release", "/whole/follow/up/release", "/whole/unsettled/release", "/whole/closed/release",
            "/whole/importance/release",
            "/dynamic/release", "/dynamic/follow/up/release", "/dynamic/unsettled/release",
            "/dynamic/closed/release", "/dynamic/importance/release"})
    @ApiOperation("释放客户")
    @SysLog(value = "释放客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.RELEASE)
    public BaseResult<Integer> release(@Validated @RequestBody CrmReleaseReqVo crmReleaseReqVo) {
        return crmCustomerBaseService.release(crmReleaseReqVo.getCustomerIds(), crmReleaseReqVo);
    }

    /**
     * 批量删除客户信息
     *
     * @param crmDel 删除客户数据
     * @return 删除的客户数量
     */
    @ApiOperation("批量删除客户信息")
    @PostMapping({"/delete", "/follow/up/delete", "/unsettled/delete", "/closed/delete",
            "/importance/delete",
            "/team/delete", "/team/follow/up/delete", "/team/unsettled/delete", "/team/closed/delete",
            "/team/importance/delete",
            "/whole/delete", "/whole/follow/up/delete", "/whole/unsettled/delete", "/whole/closed/delete",
            "/whole/importance/delete",
            "/dynamic/delete", "/dynamic/follow/up/delete", "/dynamic/unsettled/delete",
            "/dynamic/closed/delete", "/dynamic/importance/delete"})
    @SysLog(value = "批量删除客户信息", logType = LogEnumType.DEL)
    @CrmOperationLog(operateType = OperateTypeEnum.DEL)
    public BaseResult<Object> delete(@RequestBody CrmDelVo crmDel) {
        crmDel.setAuthority(Boolean.TRUE);
        crmDel.setRecycleType(RecycleTypeEnum.RECYCLE.getType());
        crmDel.setDeleteType(NumberConstants.ZERO);
        return crmCustomerBaseService.delete(crmDel, true);
    }

    /**
     * 批量字段修改
     *
     * @param crmCustomerModifyField 批量修改的数据
     * @return 批量修改的数据条数
     */
    @ApiOperation("字段修改")
    @PostMapping({"/modify/field", "/unsettled/modify/field", "/closed/modify/field",
            "/importance/modify/field", "dynamic/importance/modify/field", "/follow/up/modify/field",
            "/dynamic/modify/field", "/dynamic/follow/up/modify/field", "/dynamic/unsettled/modify/field",
            "/dynamic/closed/modify/field", "/dynamic/importance/field"})
    @SysLog(value = "字段修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> modifyField(@RequestBody CrmCustomerModifyFieldVo crmCustomerModifyField) {
        return crmCustomerBaseService.modifyField(crmCustomerModifyField);
    }

    /**
     * 判断是否可以交接客户
     *
     * @param customerIds 客户id集合
     * @return 是否可以交接自己的客户
     */
    @ApiOperation("判断客户是否可以交接")
    @PostMapping("handed/over")
    public BaseResult<Object> handedOver(@RequestBody List<Long> customerIds) {
        return crmCustomerBaseService.handedOver(customerIds);
    }

    /**
     * 批量交接时判断客户是否可以交接
     *
     * @param crmCustomerBasePageSelVo 客户查询参数
     * @return 是否可以交接自己的客户
     */
    @ApiOperation("批量交接时判断客户是否可以交接")
    @PostMapping("/batch/handed/over")
    public BaseResult<Object> batchHandedOver(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseService.batchHandedOver(crmCustomerBasePageSelVo);
    }

    /**
     * 交接分管人
     *
     * @param crmCustomerHandoverVo 交接分管人参数
     * @return 个数
     */
    @ApiOperation("交接分管人")
    @PostMapping("/change/person/charge")
    @SysLog(value = "交接分管人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> changePersonCharge(@Validated @RequestBody CrmCustomerHandoverVo crmCustomerHandoverVo) {
        return crmCustomerBaseTwoService.changePersonCharge(crmCustomerHandoverVo.getCustomerIds(), crmCustomerHandoverVo);
    }

    /**
     * 批量交接分管人
     *
     * @param crmCustomerHandoverVo 交接分管人参数
     * @return 个数
     */
    @ApiOperation("批量交接分管人")
    @PostMapping("/batch/change/person/charge")
    @SysLog(value = "批量交接分管人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchChangePersonCharge(@RequestBody CrmCustomerHandoverVo crmCustomerHandoverVo) {
        return crmCustomerBaseService.batchChangePersonCharge(crmCustomerHandoverVo);
    }

    /**
     * 回收站数据分页列表
     *
     * @param pageSelVo 清空回收站
     * @return 回收站数据信息
     */
    @ApiOperation("回收站数据分页列表")
    @PostMapping("recycle/page")
    public BaseResult<Page<CrmCustomerListVo>> recyclePage(
            @RequestBody CrmCustomerBaseRecyclePageSelVo pageSelVo) {
        return crmCustomerBaseService.recyclePage(pageSelVo);
    }

    /**
     * 清空回收站
     *
     * @param customerIds 客户主键集合
     * @return 清空数据
     */
    @PostMapping(value = "recycle/empty")
    @ApiOperation(value = "清空回收站")
    @SysLog(value = "清空回收站", logType = LogEnumType.UPDATE)
    public BaseResult<Object> recycleEmpty(@RequestBody List<Long> customerIds) {
        return crmCustomerBaseService.recycleEmpty(customerIds);
    }

    /**
     * 回收站数据还原
     *
     * @param customerIds 客户主键集合
     * @return 还原数据
     */
    @PostMapping(value = "recycle/recovery")
    @ApiOperation("回收站还原")
    @SysLog(value = "回收站还原", logType = LogEnumType.UPDATE)
    public BaseResult<Object> recycleRecovery(@RequestBody List<Long> customerIds) {
        return crmCustomerBaseService.recycleRecovery(customerIds);
    }

    /**
     * 查询的分管人是否可用
     *
     * @param crmAvailableChargeUserVo 客户以及分管人信息
     * @return 分管人是否可用
     */
    @PostMapping(value = "available/user")
    @ApiOperation("查询的分管人是否可用")
    public BaseResult<Object> availableChargeUser(@RequestBody CrmAvailableChargeUserVo crmAvailableChargeUserVo) {
        return crmCustomerBaseService.availableChargeUser(crmAvailableChargeUserVo);
    }


    /**
     * 查询客户的分管人
     *
     * @param customerId 客户以及分管人信息
     * @return 分管人是否可用
     */
    @GetMapping(value = "change/users/{customerId}")
    @ApiOperation("查询客户的分管人")
    public BaseResult<Object> chargeUsers(@PathVariable("customerId") Long customerId) {
        return BaseResult.ofSuccess(crmCustomerBaseService.chargeUsers(customerId));
    }


    /**
     * 获取所有部门信息
     *
     * @return 返回可选范围内部门信息
     */
    @PostMapping(value = "dept")
    @ApiOperation("查询部门信息")
    public BaseResult<List<SysDept>> getDeptList(@RequestBody CrmCustomerBasePageSelVo crmCustomerBasePageSel) {
        return crmCustomerBaseService.getDeptList(crmCustomerBasePageSel);
    }

    /**
     * 详情权限校验
     *
     * @param id       客户档案id
     * @param billType 单据类型（可选，如12=内销订单，13=出口订单，3=采购订单）
     * @param billId   单据ID（可选，订单主键）
     * @return 是否成功
     */
    @ApiOperation("详情权限校验")
    @PostMapping("/auth/check/detail/{id}")
    public BaseResult<CrmCustomerVo> detailPermissionCheck(
            @PathVariable("id") Long id,
            @ApiParam("单据类型") @RequestParam(required = false) Integer billType,
            @ApiParam("单据ID") @RequestParam(required = false) Long billId) {
        return crmCustomerBaseService.detailPermissionCheck(id, billType, billId);
    }

    /**
     * 销售订单客户权限校验
     *
     * @param customerId 客户档案id
     * @return 是否成功
     */
    @ApiOperation("销售订单客户权限校验-----已无用")
    @PostMapping("/auth/check/sale/{id}")
    public BaseResult<Object> checkSaleOrderCrmAuth(@PathVariable("id") Long customerId) {
        return crmCustomerBaseService.checkSaleOrderCrmAuth(customerId);
    }

    /**
     * 标记监管客户
     * 该接口用于将特定的客户标记为监管客户。通过传入客户的ID，后台会进行相应的标记操作。
     *
     * @param customerId 客户的ID，用于指定需要被标记的客户。
     * @param status     标记的监管状态，true表示标记为监管客户，false表示取消标记。
     * @return 返回操作结果，包含操作是否成功等信息。
     */
    @ApiOperation("标记监管客户")
    @SysLog(value = "标记监管客户", logType = LogEnumType.UPDATE)
    @PostMapping("/markSupervise/{id}/{status}")
    public BaseResult<Object> markSupervise(@PathVariable("id") Long customerId,
                                            @PathVariable("status") Boolean status) {
        return crmCustomerBaseService.markSupervise(customerId, status);
    }

    /**
     * 标记红旗客户
     *
     * @param customerId 客户的ID，用于指定要标记为红旗客户的特定客户。
     * @param status     红旗状态，true表示标记为红旗客户，false表示取消标记。
     * @return 返回一个基础结果对象，包含操作结果的信息。
     */
    @ApiOperation("标记红旗客户")
    @SysLog(value = "标记红旗客户", logType = LogEnumType.UPDATE)
    @PostMapping("/markRed/{id}/{status}")
    public BaseResult<Object> markRed(@PathVariable("id") Long customerId, @PathVariable("status") Boolean status) {
        return crmCustomerBaseService.markRed(customerId, status);
    }

    @ApiOperation("客户字段重复性校验")
    @PostMapping("/duplicateCheck")
    public BaseResult<Object> duplicateCheck(@RequestBody CrmEditDataVo crmEditDataVo) {
        return BaseResult.ofSuccess(crmCustomerBaseService.duplicateCheck(crmEditDataVo));
    }

    @PostMapping("contact/insert")
    @SysLog(value = "新增客户联系人", logType = LogEnumType.INSERT)
    @ApiOperation(value = "新增客户联系人", notes = "contactVo")
    public BaseResult<Object> insertContact(@Validated({InsertGroup.class}) @RequestBody SysContactVo sysContactVo) {
        return crmCustomerBaseTwoService.insertContact(sysContactVo);
    }

    /**
     * 编辑数据
     *
     * @param sysContactVo 实体
     * @return 编辑结果
     */
    @PostMapping("contact/update")
    @SysLog(value = "修改客户联系人", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "修改客户联系人", notes = "contactEditVo")
    public BaseResult<Object> updateContact(@Validated({UpdateGroup.class}) @RequestBody SysContactVo sysContactVo) {
        return crmCustomerBaseTwoService.updateContact(sysContactVo);
    }

    /**
     * 删除数据
     *
     * @param deleteReqVo rucan
     * @return 删除是否成功
     */
    @PostMapping("contact/delete")
    @SysLog(value = "批量删除", logType = LogEnumType.DEL)
    @ApiOperation(value = "批量删除", notes = "idList")
    public BaseResult<Object> delete(@Validated @RequestBody DeleteReqVo deleteReqVo) throws Exception {
        return crmCustomerBaseTwoService.deleteContact(deleteReqVo);
    }

    /**
     * 启用及禁用
     *
     * @param reqVo 启用禁用视图
     * @return 是否成功
     */
    @PostMapping("contact/enableOrDisable")
    @SysLog(value = "启用及禁用", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "启用及禁用 0启用1禁用", notes = "reqVo")
    public BaseResult<Integer> enableOrDisableContact(
            @Valid @RequestBody EnableOrDisableReqVo reqVo) throws Exception {
        return crmCustomerBaseTwoService.enableOrDisableContact(reqVo);
    }

    @ApiOperation("批量修改时查询客户数量")
    @PostMapping("/batch/edit/count")
    public BaseResult<Long> batchModifyFieldCount(@RequestBody CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        return crmCustomerBaseService.batchModifyFieldCount(crmCustomerBasePageSelVo);
    }

    /**
     * 全量处理客户与邮件的历史数据
     *
     * @return 联系人信息
     */
    @PostMapping("dealCrmRepeatEmail")
    @ApiOperation("全量处理客户联系人邮箱重复数据")
    public BaseResult<Object> dealCrmRepeatEmail() {
        return crmCustomerBaseTwoService.dealCrmRepeatEmail();
    }

    /**
     * 处理单个客户与全量邮件的历史数据
     *
     * @param customerId 客户id
     */
    @PostMapping("allDealHistoryMailData/{customerId}")
    @ApiOperation("处理单个客户与全量邮件的历史数据")
    public BaseResult<Object> allDealSingCustomerHistoryMail(@PathVariable Long customerId) {
        return crmCustomerBaseTwoService.allDealSingCustomerHistoryMail(customerId);
    }

    /**
     * 全量处理客户与邮件的历史数据
     *
     * @param reqVo 处理数据请求Vo
     * @return 联系人信息
     */
    @PostMapping("allDealHistoryMailData")
    @ApiOperation("全量处理客户与邮件的历史数据")
    public BaseResult<Object> allDealHistoryMailData(@RequestBody CrmHistoryMailDataReqVo reqVo) {
        return crmCustomerBaseTwoService.allDealHistoryMailData(reqVo);
    }

    /**
     * 增量处理客户与邮件的历史数据
     *
     * @param reqVo 处理数据请求Vo
     * @return 联系人信息
     */
    @PostMapping("incDealHistoryMailData")
    @ApiOperation("增量处理客户与邮件的历史数据")
    public BaseResult<Object> incDealHistoryMailData(@RequestBody CrmHistoryMailDataReqVo reqVo) {
        return crmCustomerBaseTwoService.incDealHistoryMailData(reqVo);
    }
}
