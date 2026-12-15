package com.huake.erp.form.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.form.dao.SysCustomFormMapper;
import com.huake.erp.form.entity.SysCustomForm;
import com.huake.erp.form.entity.SysCustomFormApply;
import com.huake.erp.form.entity.SysCustomFormAuth;
import com.huake.erp.form.entity.SysCustomFormFields;
import com.huake.erp.form.entity.SysCustomFormHistory;
import com.huake.erp.form.vo.req.ApprovalSetting;
import com.huake.erp.form.vo.req.BasicSetting;
import com.huake.erp.form.vo.req.DesignSetting;
import com.huake.erp.form.vo.req.ScopeSetting;
import com.huake.erp.form.vo.req.SysCustomFormPageReqVo;
import com.huake.erp.form.vo.req.SysCustomFormSaveReqVo;
import com.huake.erp.form.vo.req.SysCustomFormStatusReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormCreateByFunnelRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormPageRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormSaveRespVo;
import com.huake.erp.model.base.msg.FormErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.model.workflow.vo.req.PcsReModelSaveV2;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.service.PcsReModelService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 自定义表单设计与生命周期管理服务类
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Slf4j
@Service
public class SysCustomFormService extends ServiceImpl<SysCustomFormMapper, SysCustomForm> {

    private static final int FORM_STATUS_DISABLED = 0;
    private static final int FORM_STATUS_ENABLED = 1;
    private static final int HISTORY_STATUS_DISABLED = 0;
    private static final int HISTORY_STATUS_ENABLED = 1;
    private static final Set<String> OPTION_VALUE_SYNC_TYPES = Set.of("checkbox", "radio", "select");
    /**
     * versionNo=0 约定为草稿快照，不参与正式版本号递增。
     */
    private static final int HISTORY_VERSION_DRAFT = 0;
    private static final int FORM_SOURCE_USER_CREATED = 2;
    private static final int AUTH_TYPE_STARTER = 1;
    private static final int AUTH_TYPE_MAINTAINER = 2;
    private static final int APPROVAL_ENABLED = 1;
    private static final String SCOPE_ALL = "ALL";
    private static final String SCOPE_USER = "USER";
    private static final String SCOPE_DEPT = "DEPT";
    private static final String SCOPE_ROLE = "ROLE";

    @Resource
    private SysCustomFormCatalogService sysCustomFormCatalogService;
    @Resource
    private SysCustomFormHistoryService sysCustomFormHistoryService;
    @Resource
    private SysCustomFormAuthService sysCustomFormAuthService;
    @Resource
    private SysCustomFormApplyService sysCustomFormApplyService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysUserRoleService sysUserRoleService;
    @Resource
    private PcsReModelService pcsReModelService;
    @Resource
    private SysCustomFormFieldsService sysCustomFormFieldsService;

    public BaseResult<Page<SysCustomFormPageRespVo>> page(SysCustomFormPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> maintainerReachUserIds = getMaintainerReachUserIds(simpleUser);
        Page<SysCustomFormPageRespVo> result = baseMapper.page(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()),
                reqVo, simpleUser.getOrgId(), maintainerReachUserIds);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<SysCustomFormCreateByFunnelRespVo>> createByFunnel(SysCustomFormPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> maintainerReachUserIds = getMaintainerReachUserIds(simpleUser);
        Page<SysCustomFormCreateByFunnelRespVo> result = baseMapper.createByFunnel(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()),
                reqVo, simpleUser.getOrgId(), maintainerReachUserIds);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Object> checkDelete(List<Long> ids) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_DELETE_ID_EMPTY);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> formIds = normalizeIds(ids);
        if (formIds.isEmpty()) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_DELETE_ID_EMPTY);
        }
        FormOperationValidationContext context = validateDeleteForms(formIds, simpleUser);
        return Objects.nonNull(context.errorResult) ? context.errorResult : BaseResult.ofSuccess();
    }

    public BaseResult<SysCustomFormDetailRespVo> detail(Long id) {
        if (JHLongUtil.isNullOrZero(id)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        SysCustomForm form = getOne(new LambdaQueryWrapper<SysCustomForm>()
                .eq(SysCustomForm::getId, id)
                .eq(SysCustomForm::getOrgId, orgId));
        if (Objects.isNull(form)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
        }
        List<Long> deptIds = getCurrentDeptIds(simpleUser.getUserId());
        Set<Long> roleIds = getCurrentRoleIds(simpleUser);
        Set<Long> maintainerReachUserIds = getMaintainerReachUserIds(simpleUser);
        if (!hasStarterAuth(form.getId(), simpleUser, deptIds, roleIds)
                && !hasMaintainerAuth(form.getId(), simpleUser, maintainerReachUserIds)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
        }

        SysCustomFormDetailRespVo respVo = new SysCustomFormDetailRespVo();
        respVo.setId(form.getId());
        respVo.setCatalogId(form.getCatalogId());
        respVo.setFormName(form.getFormName());
        respVo.setDescription(form.getDescription());
        respVo.setFormStatus(form.getFormStatus());
        respVo.setFormSource(form.getFormSource());
        respVo.setCreateTime(form.getCreateTime());

        SysUser user = sysUserService.getById(form.getCreateBy());
        if (Objects.nonNull(user)) {
            respVo.setCreateName(user.getRealName());
        }

        com.huake.erp.form.vo.resp.BasicSetting basicSetting = new com.huake.erp.form.vo.resp.BasicSetting();
        basicSetting.setFormName(form.getFormName());
        basicSetting.setDescription(form.getDescription());
        basicSetting.setIsApproval(form.getIsApproval());
        fillScopeSetting(basicSetting, form.getId(), orgId);
        respVo.setBasicSetting(basicSetting);

        SysCustomFormHistory history = getActiveHistory(form.getId(), orgId);
        com.huake.erp.form.vo.resp.DesignSetting designSetting = new com.huake.erp.form.vo.resp.DesignSetting();
        if (Objects.nonNull(history)) {
            designSetting.setRulesJson(history.getRules());
            designSetting.setOptionsJson(history.getOptions());
        }
        respVo.setDesignSetting(designSetting);

        respVo.setApprovalSetting(buildApprovalSetting(Objects.isNull(history) ? null : history.getId()));
        return BaseResult.ofSuccess(respVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysCustomFormSaveRespVo> save(SysCustomFormSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        SysCustomForm form = new SysCustomForm();
        if (Objects.nonNull(reqVo) && !JHLongUtil.isNullOrZero(reqVo.getId())) {
            form = getOrCreateForm(reqVo.getId(), user.getOrgId());
            if (Objects.isNull(form)) {
                return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
            }
            Set<Long> maintainerReachUserIds = getMaintainerReachUserIds(user);
            if (!hasMaintainerAuth(form.getId(), user, maintainerReachUserIds)) {
                return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NO_MAINTAINER_AUTH);
            }
        }
        BaseResult<SysCustomFormSaveRespVo> validateResult = validateSaveReq(reqVo, user.getOrgId());
        if (Objects.nonNull(validateResult)) {
            return validateResult;
        }

        boolean enable = Boolean.TRUE.equals(reqVo.getEnable());
        BasicSetting basicSetting = reqVo.getBasicSetting();
        form.setCatalogId(reqVo.getCatalogId());
        form.setFormName(StringUtils.trim(basicSetting.getFormName()));
        form.setDescription(StringUtils.trimToEmpty(basicSetting.getDescription()));
        form.setIsApproval(basicSetting.getIsApproval());
        form.setFormStatus(enable ? FORM_STATUS_ENABLED : FORM_STATUS_DISABLED);
        if (Objects.isNull(form.getId())) {
            form.setFormSource(FORM_SOURCE_USER_CREATED);
            form.setOrgId(user.getOrgId());
            save(form);
        } else {
            updateById(form);
        }

        ApprovalSetting effectiveApprovalSetting = resolveEffectiveApprovalSetting(form, reqVo.getApprovalSetting(), user.getOrgId());
        boolean forcePublishNewVersion = enable
                && shouldForcePublishNewVersionByApproval(form, effectiveApprovalSetting, user.getOrgId());
        SysCustomFormHistory targetHistory = handleHistoryAfterSave(form.getId(), reqVo.getDesignSetting(),
                user.getOrgId(), enable, forcePublishNewVersion);
        replaceAuth(form.getId(), basicSetting, user);

        if (Objects.equals(form.getIsApproval(), APPROVAL_ENABLED)) {
            BaseResult<?> workflowResult = saveWorkflow(form,
                    Objects.isNull(targetHistory) ? null : targetHistory.getId(),
                    effectiveApprovalSetting,
                    enable);
            if (!workflowResult.isSuccess()) {
                return BaseResult.ofFail(workflowResult.getCode(), workflowResult.getMsg());
            }
        } else if (Objects.nonNull(targetHistory) && isDraftHistory(targetHistory)) {
            // 审批关闭后仅清理当前草稿历史的流程模型，保留旧正式版本供历史申请继续使用。
            BaseResult<Object> clearResult = clearWorkflow(targetHistory.getId());
            if (!clearResult.isSuccess()) {
                return BaseResult.ofFail(clearResult.getCode(), clearResult.getMsg());
            }
        }

        SysCustomFormSaveRespVo respVo = new SysCustomFormSaveRespVo();
        respVo.setId(form.getId());
        respVo.setFormStatus(form.getFormStatus());
        return BaseResult.ofSuccess(respVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        BaseResult<Object> checkResult = checkDelete(ids);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> formIds = normalizeIds(ids);
        Long orgId = simpleUser.getOrgId();

        List<Long> historyIds = sysCustomFormHistoryService.list(new LambdaQueryWrapper<SysCustomFormHistory>()
                        .select(SysCustomFormHistory::getId)
                        .in(SysCustomFormHistory::getFormId, formIds)
                        .eq(SysCustomFormHistory::getOrgId, orgId))
                .stream()
                .map(SysCustomFormHistory::getId)
                .filter(Objects::nonNull)
                .toList();
        List<Long> workflowBillIds = new ArrayList<>(historyIds);
        workflowBillIds.addAll(formIds);
        BaseResult<Object> clearWorkflowResult = clearWorkflowByBillIds(workflowBillIds);
        if (!clearWorkflowResult.isSuccess()) {
            return clearWorkflowResult;
        }
        sysCustomFormAuthService.remove(new LambdaUpdateWrapper<SysCustomFormAuth>()
                .in(SysCustomFormAuth::getFormId, formIds)
                .eq(SysCustomFormAuth::getOrgId, orgId));
        sysCustomFormHistoryService.remove(new LambdaUpdateWrapper<SysCustomFormHistory>()
                .in(SysCustomFormHistory::getFormId, formIds)
                .eq(SysCustomFormHistory::getOrgId, orgId));
        removeByIds(formIds);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkEnableOrDisable(SysCustomFormStatusReqVo reqVo) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getId())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
        }
        if (!Objects.equals(reqVo.getFormStatus(), FORM_STATUS_DISABLED)
                && !Objects.equals(reqVo.getFormStatus(), FORM_STATUS_ENABLED)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_STATUS_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        FormOperationValidationContext context = validateEnableOrDisableForms(List.of(reqVo.getId()),
                reqVo.getFormStatus(), simpleUser);
        return Objects.nonNull(context.errorResult) ? context.errorResult : BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> enableOrDisable(SysCustomFormStatusReqVo reqVo) {
        BaseResult<Object> checkResult = checkEnableOrDisable(reqVo);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        FormOperationValidationContext context = validateEnableOrDisableForms(List.of(reqVo.getId()),
                reqVo.getFormStatus(), simpleUser);
        if (Objects.nonNull(context.errorResult)) {
            return context.errorResult;
        }

        if (Objects.equals(reqVo.getFormStatus(), FORM_STATUS_DISABLED)) {
            for (SysCustomForm form : context.forms) {
                ApprovalSetting effectiveApprovalSetting = null;
                if (Objects.equals(form.getIsApproval(), APPROVAL_ENABLED)) {
                    // 禁用时会先切换激活历史，需提前读取当前流程配置，避免草稿历史因未绑定流程而丢失审批设置。
                    effectiveApprovalSetting = resolveEffectiveApprovalSetting(form, null, simpleUser.getOrgId());
                }
                SysCustomFormHistory draftHistory = prepareDraftHistory(form.getId(), simpleUser.getOrgId());
                if (Objects.isNull(draftHistory)) {
                    return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPROVAL_REQUIRED);
                }
                if (Objects.equals(form.getIsApproval(), APPROVAL_ENABLED)) {
                    BaseResult<?> workflowResult = saveWorkflow(form, draftHistory.getId(), effectiveApprovalSetting, false);
                    if (!workflowResult.isSuccess()) {
                        return BaseResult.ofFail(workflowResult.getCode(), workflowResult.getMsg());
                    }
                } else {
                    BaseResult<Object> clearResult = clearWorkflow(draftHistory.getId());
                    if (!clearResult.isSuccess()) {
                        return clearResult;
                    }
                }
            }
        } else {
            for (SysCustomForm form : context.forms) {
                ApprovalSetting effectiveApprovalSetting = resolveEffectiveApprovalSetting(form, null, simpleUser.getOrgId());
                boolean forcePublishNewVersion = shouldForcePublishNewVersionByApproval(form,
                        effectiveApprovalSetting,
                        simpleUser.getOrgId());
                SysCustomFormHistory targetHistory = publishHistoryWhenEnable(form.getId(),
                        simpleUser.getOrgId(),
                        forcePublishNewVersion);
                if (Objects.isNull(targetHistory)) {
                    return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPROVAL_REQUIRED);
                }
                if (Objects.equals(form.getIsApproval(), APPROVAL_ENABLED)) {
                    BaseResult<?> workflowResult = saveWorkflow(form, targetHistory.getId(), effectiveApprovalSetting, true);
                    if (!workflowResult.isSuccess()) {
                        return BaseResult.ofFail(workflowResult.getCode(), workflowResult.getMsg());
                    }
                }
            }
        }

        context.forms.forEach(item -> item.setFormStatus(reqVo.getFormStatus()));
        updateBatchById(context.forms);
        return BaseResult.ofSuccess();
    }

    private FormOperationValidationContext validateDeleteForms(List<Long> formIds, SimpleUserInfo user) {
        FormOperationValidationContext context = loadMaintainerForms(formIds, user);
        if (Objects.nonNull(context.errorResult)) {
            return context;
        }
        if (context.forms.stream().anyMatch(item -> Objects.equals(item.getFormStatus(), FORM_STATUS_ENABLED))) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_STATUS_CAN_NOT_DELETE);
            return context;
        }
        List<Long> referenceFormIds = sysCustomFormApplyService.list(new LambdaQueryWrapper<SysCustomFormApply>()
                        .select(SysCustomFormApply::getFormId)
                        .in(SysCustomFormApply::getFormId, context.formIds)
                        .eq(SysCustomFormApply::getOrgId, user.getOrgId()))
                .stream()
                .map(SysCustomFormApply::getFormId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (!referenceFormIds.isEmpty()) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_USED_CAN_NOT_DELETE);
        }
        return context;
    }

    private FormOperationValidationContext validateEnableOrDisableForms(List<Long> formIds,
                                                                        Integer formStatus,
                                                                        SimpleUserInfo user) {
        FormOperationValidationContext context = loadMaintainerForms(formIds, user);
        if (Objects.nonNull(context.errorResult) || !Objects.equals(formStatus, FORM_STATUS_ENABLED)) {
            return context;
        }
        List<Long> approvalFormIds = context.forms.stream()
                .filter(item -> Objects.equals(item.getIsApproval(), APPROVAL_ENABLED))
                .map(SysCustomForm::getId)
                .toList();
        if (approvalFormIds.isEmpty()) {
            return context;
        }
        Map<Long, SysCustomFormHistory> activeHistoryMap = getActiveHistoryMap(approvalFormIds, user.getOrgId());
        if (activeHistoryMap.size() != approvalFormIds.size()) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPROVAL_REQUIRED);
            return context;
        }
        context.latestWorkflowModelMap = getLatestWorkflowModelMap(activeHistoryMap.values().stream()
                .map(SysCustomFormHistory::getId)
                .toList(), user.getOrgId());
        boolean missingWorkflow = activeHistoryMap.values().stream()
                .anyMatch(history -> Objects.isNull(context.latestWorkflowModelMap.get(history.getId())));
        if (missingWorkflow) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPROVAL_REQUIRED);
            return context;
        }
        // 启用前先做可部署性预校验，避免前置校验与真实启用结果不一致。
        for (SysCustomFormHistory history : activeHistoryMap.values()) {
            PcsReModel model = context.latestWorkflowModelMap.get(history.getId());
            if (pcsReModelService.hasEnabledDeploy(model.getId())) {
                continue;
            }
            BaseResult<Object> checkDeployableResult = pcsReModelService.checkDeployable(model.getId());
            if (!checkDeployableResult.isSuccess()) {
                context.errorResult = BaseResult.ofFail(checkDeployableResult.getCode(),
                        checkDeployableResult.getMsg(), null, checkDeployableResult.getArgs());
                return context;
            }
        }
        return context;
    }

    private FormOperationValidationContext loadMaintainerForms(List<Long> formIds, SimpleUserInfo user) {
        FormOperationValidationContext context = new FormOperationValidationContext();
        context.formIds = formIds;
        context.forms = list(new LambdaQueryWrapper<SysCustomForm>()
                .in(SysCustomForm::getId, formIds)
                .eq(SysCustomForm::getOrgId, user.getOrgId()));
        if (context.forms.size() != formIds.size()) {
            context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NOT_EXIST);
            return context;
        }

        List<SysCustomFormAuth> authList = sysCustomFormAuthService.list(new LambdaQueryWrapper<SysCustomFormAuth>()
                .eq(SysCustomFormAuth::getOrgId, user.getOrgId())
                .eq(SysCustomFormAuth::getAuthType, AUTH_TYPE_MAINTAINER)
                .in(SysCustomFormAuth::getFormId, formIds));
        Map<Long, List<SysCustomFormAuth>> authMap = authList.stream()
                .collect(Collectors.groupingBy(SysCustomFormAuth::getFormId));
        Set<Long> maintainerReachUserIds = getMaintainerReachUserIds(user);
        Map<Long, Set<Long>> roleUserIdMap = getMaintainerRoleUserIdMap(authList, user.getTenantId());
        for (SysCustomForm form : context.forms) {
            if (!hasMaintainerAuth(authMap.get(form.getId()), maintainerReachUserIds, roleUserIdMap)) {
                context.errorResult = BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NO_MAINTAINER_AUTH);
                return context;
            }
        }
        return context;
    }

    private Map<Long, PcsReModel> getLatestWorkflowModelMap(List<Long> billIds, Long orgId) {
        if (Objects.isNull(billIds) || billIds.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return pcsReModelService.list(new LambdaQueryWrapper<PcsReModel>()
                        .in(PcsReModel::getBillId, billIds)
                        .eq(PcsReModel::getOrgId, orgId))
                .stream()
                .filter(item -> Objects.nonNull(item.getBillId()))
                .collect(Collectors.toMap(PcsReModel::getBillId, item -> item,
                        (left, right) -> left.getId() > right.getId() ? left : right));
    }

    private BaseResult<SysCustomFormSaveRespVo> validateSaveReq(SysCustomFormSaveReqVo reqVo, Long orgId) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getBasicSetting())) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NAME_EMPTY);
        }
        BasicSetting basicSetting = reqVo.getBasicSetting();
        String formName = StringUtils.trim(basicSetting.getFormName());
        if (StringUtils.isBlank(formName)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NAME_EMPTY);
        }
        if (formName.length() > 50) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_NAME_TOO_LONG);
        }
        if (StringUtils.length(StringUtils.trimToEmpty(basicSetting.getDescription())) > 200) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_DESCRIPTION_TOO_LONG);
        }
        BaseResult<SysCustomFormSaveRespVo> starterValidate = validateScope(basicSetting.getStarterScope(), true);
        if (Objects.nonNull(starterValidate)) {
            return starterValidate;
        }
        BaseResult<SysCustomFormSaveRespVo> maintainerValidate = validateScope(basicSetting.getMaintainerScope(), false);
        if (Objects.nonNull(maintainerValidate)) {
            return maintainerValidate;
        }
        BaseResult<SysCustomFormSaveRespVo> starterRoleValidate = validateRoleScope(basicSetting.getStarterScope(), true, orgId);
        if (Objects.nonNull(starterRoleValidate)) {
            return starterRoleValidate;
        }
        BaseResult<SysCustomFormSaveRespVo> maintainerRoleValidate = validateRoleScope(basicSetting.getMaintainerScope(), false, orgId);
        if (Objects.nonNull(maintainerRoleValidate)) {
            return maintainerRoleValidate;
        }
        if (!sysCustomFormCatalogService.existsCatalog(reqVo.getCatalogId(), orgId)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_CATALOG_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(reqVo.getEnable())
                && Objects.equals(basicSetting.getIsApproval(), APPROVAL_ENABLED)
                && isApprovalSettingMissing(reqVo.getApprovalSetting())
                && Objects.isNull(getCurrentWorkflowModel(getCurrentActiveHistoryId(reqVo.getId(), orgId)))) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPROVAL_REQUIRED);
        }
        return null;
    }

    private BaseResult<SysCustomFormSaveRespVo> validateRoleScope(ScopeSetting scopeSetting, boolean starter, Long orgId) {
        if (Objects.isNull(scopeSetting) || !StringUtils.equals(scopeSetting.getType(), SCOPE_ROLE)) {
            return null;
        }
        List<Long> roleIds = scopeSetting.getRoleIds().stream().filter(Objects::nonNull).distinct().toList();
        List<SysRole> roles = sysRoleService.getAllRoleByIds(roleIds).stream()
                .filter(item -> Objects.equals(item.getOrgId(), orgId))
                .toList();
        if (roles.size() != roleIds.size()) {
            return BaseResult.ofFail(starter ? FormErrorCode.CUSTOM_FORM_STARTER_SCOPE_EMPTY : FormErrorCode.CUSTOM_FORM_MAINTAINER_SCOPE_EMPTY);
        }
        return null;
    }

    private BaseResult<SysCustomFormSaveRespVo> validateScope(ScopeSetting scopeSetting, boolean starter) {
        if (Objects.isNull(scopeSetting) || StringUtils.isBlank(scopeSetting.getType())) {
            return BaseResult.ofFail(starter ? FormErrorCode.CUSTOM_FORM_STARTER_SCOPE_EMPTY : FormErrorCode.CUSTOM_FORM_MAINTAINER_SCOPE_EMPTY);
        }
        if (starter && !StringUtils.equalsAny(scopeSetting.getType(), SCOPE_ALL, SCOPE_USER, SCOPE_DEPT, SCOPE_ROLE)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_SCOPE_TYPE_INVALID);
        }
        if (!starter && !StringUtils.equalsAny(scopeSetting.getType(), SCOPE_USER, SCOPE_ROLE)) {
            return BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_SCOPE_TYPE_INVALID);
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_USER)
                && (Objects.isNull(scopeSetting.getUserIds()) || scopeSetting.getUserIds().isEmpty())) {
            return BaseResult.ofFail(starter ? FormErrorCode.CUSTOM_FORM_STARTER_SCOPE_EMPTY : FormErrorCode.CUSTOM_FORM_MAINTAINER_SCOPE_EMPTY);
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_DEPT)
                && (Objects.isNull(scopeSetting.getDeptIds()) || scopeSetting.getDeptIds().isEmpty())) {
            return BaseResult.ofFail(starter ? FormErrorCode.CUSTOM_FORM_STARTER_SCOPE_EMPTY : FormErrorCode.CUSTOM_FORM_MAINTAINER_SCOPE_EMPTY);
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_ROLE)
                && (Objects.isNull(scopeSetting.getRoleIds()) || scopeSetting.getRoleIds().isEmpty())) {
            return BaseResult.ofFail(starter ? FormErrorCode.CUSTOM_FORM_STARTER_SCOPE_EMPTY : FormErrorCode.CUSTOM_FORM_MAINTAINER_SCOPE_EMPTY);
        }
        return null;
    }

    private SysCustomForm getOrCreateForm(Long id, Long orgId) {
        if (JHLongUtil.isNullOrZero(id)) {
            return new SysCustomForm();
        }
        return getOne(new LambdaQueryWrapper<SysCustomForm>()
                .eq(SysCustomForm::getId, id)
                .eq(SysCustomForm::getOrgId, orgId));
    }

    private SysCustomFormHistory handleHistoryAfterSave(Long formId,
                                                        DesignSetting designSetting,
                                                        Long orgId,
                                                        boolean enable,
                                                        boolean forcePublishNewVersion) {
        String rulesJson = normalizeRulesJsonContent(Objects.isNull(designSetting) ? null : designSetting.getRulesJson());
        String optionsJson = normalizeJsonContent(Objects.isNull(designSetting) ? null : designSetting.getOptionsJson());
        if (enable) {
            return publishFormalHistory(formId, rulesJson, optionsJson, orgId, forcePublishNewVersion);
        }
        return saveOrUpdateDraftHistory(formId, rulesJson, optionsJson, orgId);
    }

    private SysCustomFormHistory prepareDraftHistory(Long formId, Long orgId) {
        SysCustomFormHistory activeHistory = getActiveHistory(formId, orgId);
        if (isDraftHistory(activeHistory)) {
            return activeHistory;
        }
        SysCustomFormHistory latestFormalHistory = getLatestFormalHistory(formId, orgId);
        String rulesJson = normalizeJsonContent(Objects.nonNull(activeHistory) ? activeHistory.getRules()
                : Objects.isNull(latestFormalHistory) ? null : latestFormalHistory.getRules());
        String optionsJson = normalizeJsonContent(Objects.nonNull(activeHistory) ? activeHistory.getOptions()
                : Objects.isNull(latestFormalHistory) ? null : latestFormalHistory.getOptions());
        return saveOrUpdateDraftHistory(formId, rulesJson, optionsJson, orgId);
    }

    private SysCustomFormHistory publishHistoryWhenEnable(Long formId, Long orgId, boolean forcePublishNewVersion) {
        SysCustomFormHistory activeHistory = getActiveHistory(formId, orgId);
        SysCustomFormHistory latestFormalHistory = getLatestFormalHistory(formId, orgId);
        String rulesJson = normalizeJsonContent(Objects.nonNull(activeHistory) ? activeHistory.getRules()
                : Objects.isNull(latestFormalHistory) ? null : latestFormalHistory.getRules());
        String optionsJson = normalizeJsonContent(Objects.nonNull(activeHistory) ? activeHistory.getOptions()
                : Objects.isNull(latestFormalHistory) ? null : latestFormalHistory.getOptions());
        return publishFormalHistory(formId, rulesJson, optionsJson, orgId, forcePublishNewVersion);
    }

    private SysCustomFormHistory saveOrUpdateDraftHistory(Long formId,
                                                          String rulesJson,
                                                          String optionsJson,
                                                          Long orgId) {
        SysCustomFormHistory activeHistory = getActiveHistory(formId, orgId);
        if (isDraftHistory(activeHistory)) {
            if (hasSameDesign(activeHistory, rulesJson, optionsJson)) {
                return activeHistory;
            }
            activeHistory.setRules(rulesJson);
            activeHistory.setOptions(optionsJson);
            activeHistory.setIsActive(HISTORY_STATUS_ENABLED);
            sysCustomFormHistoryService.updateById(activeHistory);
            replaceHistoryFields(activeHistory, rulesJson, orgId);
            return activeHistory;
        }

        removeDraftHistories(formId, orgId);
        deactivateActiveHistories(formId, orgId);
        SysCustomFormHistory draftHistory = buildHistory(formId, HISTORY_VERSION_DRAFT,
                HISTORY_STATUS_ENABLED, rulesJson, optionsJson, orgId);
        sysCustomFormHistoryService.save(draftHistory);
        replaceHistoryFields(draftHistory, rulesJson, orgId);
        return draftHistory;
    }

    private SysCustomFormHistory publishFormalHistory(Long formId,
                                                      String rulesJson,
                                                      String optionsJson,
                                                      Long orgId,
                                                      boolean forcePublishNewVersion) {
        SysCustomFormHistory latestFormalHistory = getLatestFormalHistory(formId, orgId);
        if (!forcePublishNewVersion && hasSameDesign(latestFormalHistory, rulesJson, optionsJson)) {
            deactivateActiveHistories(formId, orgId);
            latestFormalHistory.setIsActive(HISTORY_STATUS_ENABLED);
            sysCustomFormHistoryService.updateById(latestFormalHistory);
            removeDraftHistories(formId, orgId);
            return latestFormalHistory;
        }

        deactivateActiveHistories(formId, orgId);
        SysCustomFormHistory history = buildHistory(formId, getNextFormalVersionNo(formId, orgId),
                HISTORY_STATUS_ENABLED, rulesJson, optionsJson, orgId);
        sysCustomFormHistoryService.save(history);
        replaceHistoryFields(history, rulesJson, orgId);
        removeDraftHistories(formId, orgId);
        return history;
    }

    private SysCustomFormHistory getActiveHistory(Long formId, Long orgId) {
        return sysCustomFormHistoryService.getOne(new LambdaQueryWrapper<SysCustomFormHistory>()
                .eq(SysCustomFormHistory::getFormId, formId)
                .eq(SysCustomFormHistory::getOrgId, orgId)
                .eq(SysCustomFormHistory::getIsActive, HISTORY_STATUS_ENABLED)
                .orderByDesc(SysCustomFormHistory::getVersionNo)
                .last("limit 1"));
    }

    private Map<Long, SysCustomFormHistory> getActiveHistoryMap(Collection<Long> formIds, Long orgId) {
        if (Objects.isNull(formIds) || formIds.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return sysCustomFormHistoryService.list(new LambdaQueryWrapper<SysCustomFormHistory>()
                        .in(SysCustomFormHistory::getFormId, formIds)
                        .eq(SysCustomFormHistory::getOrgId, orgId)
                        .eq(SysCustomFormHistory::getIsActive, HISTORY_STATUS_ENABLED)
                        .orderByDesc(SysCustomFormHistory::getVersionNo))
                .stream()
                .collect(Collectors.toMap(SysCustomFormHistory::getFormId, item -> item, (left, right) -> left, LinkedHashMap::new));
    }

    private Long getCurrentActiveHistoryId(Long formId, Long orgId) {
        SysCustomFormHistory history = getActiveHistory(formId, orgId);
        return Objects.isNull(history) ? null : history.getId();
    }

    private SysCustomFormHistory getLatestFormalHistory(Long formId, Long orgId) {
        return sysCustomFormHistoryService.getOne(new LambdaQueryWrapper<SysCustomFormHistory>()
                .eq(SysCustomFormHistory::getFormId, formId)
                .eq(SysCustomFormHistory::getOrgId, orgId)
                .gt(SysCustomFormHistory::getVersionNo, HISTORY_VERSION_DRAFT)
                .orderByDesc(SysCustomFormHistory::getVersionNo)
                .last("limit 1"));
    }

    private Integer getNextFormalVersionNo(Long formId, Long orgId) {
        SysCustomFormHistory latestFormalHistory = getLatestFormalHistory(formId, orgId);
        return Objects.isNull(latestFormalHistory) ? 1 : latestFormalHistory.getVersionNo() + 1;
    }

    private void deactivateActiveHistories(Long formId, Long orgId) {
        sysCustomFormHistoryService.update(new LambdaUpdateWrapper<SysCustomFormHistory>()
                .eq(SysCustomFormHistory::getFormId, formId)
                .eq(SysCustomFormHistory::getOrgId, orgId)
                .eq(SysCustomFormHistory::getIsActive, HISTORY_STATUS_ENABLED)
                .set(SysCustomFormHistory::getIsActive, HISTORY_STATUS_DISABLED));
    }

    private void removeDraftHistories(Long formId, Long orgId) {
        List<Long> draftHistoryIds = sysCustomFormHistoryService.list(new LambdaQueryWrapper<SysCustomFormHistory>()
                        .select(SysCustomFormHistory::getId)
                        .eq(SysCustomFormHistory::getFormId, formId)
                        .eq(SysCustomFormHistory::getOrgId, orgId)
                        .eq(SysCustomFormHistory::getVersionNo, HISTORY_VERSION_DRAFT))
                .stream()
                .map(SysCustomFormHistory::getId)
                .filter(Objects::nonNull)
                .toList();
        if (draftHistoryIds.isEmpty()) {
            return;
        }
        BaseResult<Object> clearWorkflowResult = clearWorkflowByBillIds(draftHistoryIds);
        if (!clearWorkflowResult.isSuccess()) {
            throw new IllegalStateException(clearWorkflowResult.getMsg());
        }
        sysCustomFormFieldsService.remove(new LambdaUpdateWrapper<SysCustomFormFields>()
                .in(SysCustomFormFields::getHistoryId, draftHistoryIds)
                .eq(SysCustomFormFields::getOrgId, orgId));
        sysCustomFormHistoryService.remove(new LambdaUpdateWrapper<SysCustomFormHistory>()
                .in(SysCustomFormHistory::getId, draftHistoryIds)
                .eq(SysCustomFormHistory::getOrgId, orgId));
    }

    private SysCustomFormHistory buildHistory(Long formId,
                                              Integer versionNo,
                                              Integer isActive,
                                              String rulesJson,
                                              String optionsJson,
                                              Long orgId) {
        SysCustomFormHistory history = new SysCustomFormHistory();
        history.setFormId(formId);
        history.setVersionNo(versionNo);
        history.setIsActive(isActive);
        history.setRules(rulesJson);
        history.setOptions(optionsJson);
        history.setOrgId(orgId);
        return history;
    }

    private boolean isDraftHistory(SysCustomFormHistory history) {
        return Objects.nonNull(history)
                && Objects.equals(history.getVersionNo(), HISTORY_VERSION_DRAFT);
    }

    private boolean hasSameDesign(SysCustomFormHistory history, String rulesJson, String optionsJson) {
        return Objects.nonNull(history)
                && StringUtils.equals(normalizeJsonContent(history.getRules()), rulesJson)
                && StringUtils.equals(normalizeJsonContent(history.getOptions()), optionsJson);
    }

    private String normalizeJsonContent(String jsonContent) {
        String trimmedJson = StringUtils.trimToNull(jsonContent);
        if (Objects.isNull(trimmedJson)) {
            return null;
        }
        try {
            return JSON.toJSONString(JSON.parse(trimmedJson));
        } catch (Exception ex) {
            return trimmedJson;
        }
    }

    /**
     * 保存表单设计时，统一将指定选项控件的 value 同步为展示名称，避免前端漏传导致后续申请值不一致。
     */
    private String normalizeRulesJsonContent(String rulesJson) {
        String normalizedRulesJson = normalizeJsonContent(rulesJson);
        if (Objects.isNull(normalizedRulesJson)) {
            return null;
        }
        JSONArray rules;
        try {
            rules = JSON.parseArray(normalizedRulesJson);
        } catch (Exception ex) {
            log.warn("normalize custom form rules fail, rulesJson={}", StringUtils.abbreviate(normalizedRulesJson, 200), ex);
            return normalizedRulesJson;
        }
        syncOptionValueByLabel(rules);
        return normalizeJsonContent(JSON.toJSONString(rules));
    }

    //todo  二期需要删除此逻辑，前端已经实现
    private void syncOptionValueByLabel(JSONArray rules) {
        if (Objects.isNull(rules) || rules.isEmpty()) {
            return;
        }
        for (int i = 0; i < rules.size(); i++) {
            Object node = rules.get(i);
            if (!(node instanceof JSONObject rule)) {
                continue;
            }
            syncCurrentRuleOptions(rule);
            JSONArray children = rule.getJSONArray("children");
            if (Objects.nonNull(children) && !children.isEmpty()) {
                syncOptionValueByLabel(children);
            }
        }
    }

    private void syncCurrentRuleOptions(JSONObject rule) {
        if (!needSyncOptionValue(rule)) {
            return;
        }
        JSONArray options = rule.getJSONArray("options");
        if (Objects.isNull(options) || options.isEmpty()) {
            return;
        }
        for (int i = 0; i < options.size(); i++) {
            Object optionNode = options.get(i);
            if (!(optionNode instanceof JSONObject option)) {
                continue;
            }
            String label = StringUtils.trimToNull(option.getString("label"));
            if (Objects.nonNull(label)) {
                option.put("value", label);
            }
        }
    }

    private boolean needSyncOptionValue(JSONObject rule) {
        String compareType = StringUtils.lowerCase(StringUtils.defaultIfBlank(rule.getString("_fc_drag_tag"),
                rule.getString("type")));
        return OPTION_VALUE_SYNC_TYPES.contains(compareType);
    }

    private void replaceAuth(Long formId, BasicSetting basicSetting, SimpleUserInfo user) {
        sysCustomFormAuthService.remove(new LambdaUpdateWrapper<SysCustomFormAuth>()
                .eq(SysCustomFormAuth::getFormId, formId)
                .eq(SysCustomFormAuth::getOrgId, user.getOrgId()));

        List<SysCustomFormAuth> authList = new ArrayList<>();
        appendScopeAuth(authList, formId, AUTH_TYPE_STARTER, basicSetting.getStarterScope(), user);
        appendScopeAuth(authList, formId, AUTH_TYPE_MAINTAINER, basicSetting.getMaintainerScope(), user);
        if (!authList.isEmpty()) {
            sysCustomFormAuthService.saveBatch(authList);
        }
    }

    private void appendScopeAuth(List<SysCustomFormAuth> authList,
                                 Long formId,
                                 Integer authType,
                                 ScopeSetting scopeSetting,
                                 SimpleUserInfo user) {
        if (Objects.isNull(scopeSetting)) {
            return;
        }
        // 维护者权限只允许按用户或角色授权，兜底拦截异常入参，避免写入无效数据。
        if (Objects.equals(authType, AUTH_TYPE_MAINTAINER)
                && !StringUtils.equalsAny(scopeSetting.getType(), SCOPE_USER, SCOPE_ROLE)) {
            return;
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_ALL)) {
            authList.add(buildAuth(formId, authType, SCOPE_ALL, 0L, user));
            return;
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_USER) && Objects.nonNull(scopeSetting.getUserIds())) {
            scopeSetting.getUserIds().stream().filter(Objects::nonNull).distinct()
                    .forEach(item -> authList.add(buildAuth(formId, authType, SCOPE_USER, item, user)));
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_DEPT) && Objects.nonNull(scopeSetting.getDeptIds())) {
            scopeSetting.getDeptIds().stream().filter(Objects::nonNull).distinct()
                    .forEach(item -> authList.add(buildAuth(formId, authType, SCOPE_DEPT, item, user)));
        }
        if (StringUtils.equals(scopeSetting.getType(), SCOPE_ROLE) && Objects.nonNull(scopeSetting.getRoleIds())) {
            scopeSetting.getRoleIds().stream().filter(Objects::nonNull).distinct()
                    .forEach(item -> authList.add(buildAuth(formId, authType, SCOPE_ROLE, item, user)));
        }
    }

    private SysCustomFormAuth buildAuth(Long formId, Integer authType, String targetType, Long targetId, SimpleUserInfo user) {
        SysCustomFormAuth auth = new SysCustomFormAuth();
        auth.setFormId(formId);
        auth.setAuthType(authType);
        auth.setAuthTargetType(targetType);
        auth.setAuthTargetId(targetId);
        auth.setAuthCreateName(user.getRealName());
        auth.setOrgId(user.getOrgId());
        return auth;
    }

    private void replaceHistoryFields(SysCustomFormHistory history, String rulesJson, Long orgId) {
        sysCustomFormFieldsService.remove(new LambdaUpdateWrapper<SysCustomFormFields>()
                .eq(SysCustomFormFields::getHistoryId, history.getId())
                .eq(SysCustomFormFields::getOrgId, orgId));
        List<SysCustomFormFields> fieldList = parseFields(history.getId(), rulesJson, orgId);
        if (!fieldList.isEmpty()) {
            sysCustomFormFieldsService.saveBatch(fieldList);
        }
    }

    private List<SysCustomFormFields> parseFields(Long historyId, String rulesJson, Long orgId) {
        if (StringUtils.isBlank(rulesJson)) {
            return new ArrayList<>();
        }
        JSONArray rules;
        try {
            rules = JSON.parseArray(rulesJson);
        } catch (Exception ex) {
            log.warn("parse custom form fields fail, historyId={}", historyId, ex);
            return new ArrayList<>();
        }
        List<SysCustomFormFields> fieldList = new ArrayList<>();
        AtomicInteger sort = new AtomicInteger(1);
        appendFields(rules, historyId, orgId, sort, fieldList);
        return fieldList;
    }

    private void appendFields(JSONArray rules,
                              Long historyId,
                              Long orgId,
                              AtomicInteger sort,
                              List<SysCustomFormFields> fieldList) {
        for (int i = 0; i < rules.size(); i++) {
            Object node = rules.get(i);
            // 兼容文字组件等场景的纯文本子节点，避免按对象解析时报错
            if (!(node instanceof JSONObject rule)) {
                continue;
            }
            String fieldCode = StringUtils.trimToNull(rule.getString("field"));
            if (fieldCode != null) {
                SysCustomFormFields field = new SysCustomFormFields();
                field.setHistoryId(historyId);
                field.setFieldCode(fieldCode);
                field.setFieldName(StringUtils.defaultIfBlank(rule.getString("title"), fieldCode));
                field.setDataType(resolveFieldDataType(rule));
                field.setSortOrder(sort.getAndIncrement());
                field.setOrgId(orgId);
                fieldList.add(field);
            }
            JSONArray children = rule.getJSONArray("children");
            if (children != null && !children.isEmpty()) {
                appendFields(children, historyId, orgId, sort, fieldList);
            }
        }
    }

    private Integer resolveFieldDataType(JSONObject rule) {
        String propsType = null;
        JSONObject props = rule.getJSONObject("props");
        if (props != null) {
            propsType = props.getString("type");
        }
        String dragTag = StringUtils.defaultString(rule.getString("_fc_drag_tag"));
        String type = StringUtils.defaultString(rule.getString("type"));
        String compareValue = StringUtils.lowerCase(StringUtils.defaultIfBlank(propsType,
                StringUtils.defaultIfBlank(dragTag, type)));
        if (StringUtils.containsAny(compareValue, "amount", "money", "currency")) {
            return 4;
        }
        if (StringUtils.containsAny(compareValue, "date", "time", "picker")) {
            return 5;
        }
        if (StringUtils.equalsAny(compareValue, "textarea")) {
            return 2;
        }
        if (StringUtils.equalsAny(compareValue, "inputnumber", "rate", "number")) {
            return 3;
        }
        if (StringUtils.equalsAny(compareValue, "radio", "checkbox", "select", "switch")) {
            return 6;
        }
        return 1;
    }

    private void fillScopeSetting(com.huake.erp.form.vo.resp.BasicSetting basicSetting, Long formId, Long orgId) {
        List<SysCustomFormAuth> authList = sysCustomFormAuthService.list(new LambdaQueryWrapper<SysCustomFormAuth>()
                .eq(SysCustomFormAuth::getFormId, formId)
                .eq(SysCustomFormAuth::getOrgId, orgId));
        basicSetting.setStarterScope(toScopeSetting(authList, AUTH_TYPE_STARTER));
        basicSetting.setMaintainerScope(toScopeSetting(authList, AUTH_TYPE_MAINTAINER));
    }

    private com.huake.erp.form.vo.resp.ScopeSettingDetailRespVo toScopeSetting(List<SysCustomFormAuth> authList, Integer authType) {
        List<SysCustomFormAuth> currentList = authList.stream()
                .filter(item -> Objects.equals(item.getAuthType(), authType))
                .toList();
        com.huake.erp.form.vo.resp.ScopeSettingDetailRespVo scopeSetting = new com.huake.erp.form.vo.resp.ScopeSettingDetailRespVo();
        if (currentList.isEmpty()) {
            return scopeSetting;
        }
        if (currentList.stream().anyMatch(item -> StringUtils.equals(item.getAuthTargetType(), SCOPE_ALL))) {
            scopeSetting.setType(SCOPE_ALL);
            return scopeSetting;
        }

        String targetType = currentList.get(0).getAuthTargetType();
        scopeSetting.setType(targetType);
        if (StringUtils.equals(targetType, SCOPE_USER)) {
            List<Long> userIds = currentList.stream()
                    .map(SysCustomFormAuth::getAuthTargetId)
                    .filter(JHLongUtil::isNotNullOrZero)
                    .toList();
            scopeSetting.setUserIds(userIds);
            scopeSetting.setUserNames(sysUserService.listByIds(userIds).stream()
                    .filter(item -> Objects.equals(item.getOrgId(), SecurityUtil.getCurrentOrgId()))
                    .map(SysUser::getRealName)
                    .filter(StringUtils::isNotBlank)
                    .toList());
        } else if (StringUtils.equals(targetType, SCOPE_DEPT)) {
            List<Long> deptIds = currentList.stream()
                    .map(SysCustomFormAuth::getAuthTargetId)
                    .filter(JHLongUtil::isNotNullOrZero)
                    .toList();
            scopeSetting.setDeptIds(deptIds);
            scopeSetting.setDeptNames(sysDeptService.listByIds(deptIds).stream()
                    .filter(item -> Objects.equals(item.getOrgId(), SecurityUtil.getCurrentOrgId()))
                    .map(SysDept::getDeptName)
                    .filter(StringUtils::isNotBlank)
                    .toList());
        } else if (StringUtils.equals(targetType, SCOPE_ROLE)) {
            List<Long> roleIds = currentList.stream()
                    .map(SysCustomFormAuth::getAuthTargetId)
                    .filter(JHLongUtil::isNotNullOrZero)
                    .toList();
            scopeSetting.setRoleIds(roleIds);
            scopeSetting.setRoleNames(sysRoleService.getAllRoleByIds(roleIds).stream()
                    .filter(item -> Objects.equals(item.getOrgId(), SecurityUtil.getCurrentOrgId()))
                    .map(SysRole::getRoleName)
                    .filter(StringUtils::isNotBlank)
                    .toList());
        }
        return scopeSetting;
    }

    private com.huake.erp.form.vo.resp.ApprovalSetting buildApprovalSetting(Long historyId) {
        ApprovalSetting approvalSetting = loadWorkflowApprovalSetting(historyId);
        if (Objects.isNull(approvalSetting)) {
            return null;
        }
        com.huake.erp.form.vo.resp.ApprovalSetting respApprovalSetting = new com.huake.erp.form.vo.resp.ApprovalSetting();
        respApprovalSetting.setId(approvalSetting.getId());
        respApprovalSetting.setName(approvalSetting.getName());
        respApprovalSetting.setDescription(approvalSetting.getDescription());
        respApprovalSetting.setBpmn(approvalSetting.getBpmn());
        respApprovalSetting.setAgreeTrigger(approvalSetting.getAgreeTrigger());
        respApprovalSetting.setRejectTrigger(approvalSetting.getRejectTrigger());
        respApprovalSetting.setReturnTrigger(approvalSetting.getReturnTrigger());
        respApprovalSetting.setCancelTrigger(approvalSetting.getCancelTrigger());
        return respApprovalSetting;
    }

    private ApprovalSetting loadWorkflowApprovalSetting(Long historyId) {
        if (Objects.isNull(historyId)) {
            return null;
        }
        PcsReModel model = getCurrentWorkflowModel(historyId);
        if (Objects.isNull(model)) {
            return null;
        }
        PcsReModelVo modelVo = pcsReModelService.getModel(model.getId());
        ApprovalSetting approvalSetting = new ApprovalSetting();
        approvalSetting.setId(modelVo.getId());
        approvalSetting.setName(modelVo.getName());
        approvalSetting.setDescription(modelVo.getDescription());
        approvalSetting.setBpmn(modelVo.getBpmnStr());
        approvalSetting.setAgreeTrigger(modelVo.getAgreeTrigger());
        approvalSetting.setRejectTrigger(modelVo.getRejectTrigger());
        approvalSetting.setReturnTrigger(modelVo.getReturnTrigger());
        approvalSetting.setCancelTrigger(modelVo.getCancelTrigger());
        return approvalSetting;
    }

    private ApprovalSetting resolveEffectiveApprovalSetting(SysCustomForm form, ApprovalSetting approvalSetting, Long orgId) {
        if (!Objects.equals(form.getIsApproval(), APPROVAL_ENABLED)) {
            return null;
        }
        if (!isApprovalSettingMissing(approvalSetting)) {
            return approvalSetting;
        }
        return loadWorkflowApprovalSetting(getCurrentActiveHistoryId(form.getId(), orgId));
    }

    private boolean shouldForcePublishNewVersionByApproval(SysCustomForm form, ApprovalSetting approvalSetting, Long orgId) {
        SysCustomFormHistory latestFormalHistory = getLatestFormalHistory(form.getId(), orgId);
        ApprovalSetting latestFormalSetting = loadWorkflowApprovalSetting(
                Objects.isNull(latestFormalHistory) ? null : latestFormalHistory.getId());
        if (!Objects.equals(form.getIsApproval(), APPROVAL_ENABLED)) {
            return Objects.nonNull(latestFormalSetting);
        }
        if (Objects.isNull(latestFormalSetting)) {
            return !isApprovalSettingMissing(approvalSetting);
        }
        return !isSameApprovalSetting(form.getFormName(), latestFormalSetting, approvalSetting);
    }

    private boolean isSameApprovalSetting(String formName, ApprovalSetting left, ApprovalSetting right) {
        if (Objects.isNull(left) && Objects.isNull(right)) {
            return true;
        }
        if (Objects.isNull(left) || Objects.isNull(right)) {
            return false;
        }
        return StringUtils.equals(normalizeWorkflowName(formName, left.getName()), normalizeWorkflowName(formName, right.getName()))
                && StringUtils.equals(normalizeWorkflowDescription(formName, left.getDescription()), normalizeWorkflowDescription(formName, right.getDescription()))
                && StringUtils.equals(normalizeWorkflowContent(left.getBpmn()), normalizeWorkflowContent(right.getBpmn()))
                && StringUtils.equals(normalizeWorkflowContent(left.getAgreeTrigger()), normalizeWorkflowContent(right.getAgreeTrigger()))
                && StringUtils.equals(normalizeWorkflowContent(left.getRejectTrigger()), normalizeWorkflowContent(right.getRejectTrigger()))
                && StringUtils.equals(normalizeWorkflowContent(left.getReturnTrigger()), normalizeWorkflowContent(right.getReturnTrigger()))
                && StringUtils.equals(normalizeWorkflowContent(left.getCancelTrigger()), normalizeWorkflowContent(right.getCancelTrigger()));
    }

    private BaseResult<?> saveWorkflow(SysCustomForm form, Long historyId, ApprovalSetting approvalSetting, boolean enable) {
        PcsReModel currentModel = getCurrentWorkflowModel(historyId);
        if (isApprovalSettingMissing(approvalSetting)) {
            if (Objects.isNull(currentModel)) {
                return enable ? BaseResult.ofFail(FormErrorCode.CUSTOM_FORM_APPROVAL_REQUIRED) : BaseResult.ofSuccess();
            }
            if (enable && !pcsReModelService.hasEnabledDeploy(currentModel.getId())) {
                BaseResult<Object> deployResult = pcsReModelService.deployAndEnable(currentModel.getId());
                return deployResult.isSuccess()
                        ? BaseResult.ofSuccess()
                        : BaseResult.ofFail(deployResult.getCode(), deployResult.getMsg());
            }
            return BaseResult.ofSuccess();
        }
        ApprovalSetting currentApprovalSetting = loadWorkflowApprovalSetting(historyId);
        if (Objects.nonNull(currentModel) && isSameApprovalSetting(form.getFormName(), currentApprovalSetting, approvalSetting)) {
            if (enable && !pcsReModelService.hasEnabledDeploy(currentModel.getId())) {
                BaseResult<Object> deployResult = pcsReModelService.deployAndEnable(currentModel.getId());
                return deployResult.isSuccess()
                        ? BaseResult.ofSuccess()
                        : BaseResult.ofFail(deployResult.getCode(), deployResult.getMsg());
            }
            return BaseResult.ofSuccess();
        }
        String workflowName = buildWorkflowName(form.getFormName(), approvalSetting.getName());
        String workflowDescription = buildWorkflowDescription(form.getFormName(), approvalSetting.getDescription());
        PcsReModelSaveV2 workflowReq = new PcsReModelSaveV2();
        workflowReq.setId(Objects.isNull(currentModel) ? null : currentModel.getId());
        workflowReq.setBillId(historyId);
        workflowReq.setBillName(form.getFormName());
        workflowReq.setName(workflowName);
        workflowReq.setDescription(workflowDescription);
        workflowReq.setBpmn(approvalSetting.getBpmn());
        workflowReq.setAgreeTrigger(approvalSetting.getAgreeTrigger());
        workflowReq.setRejectTrigger(approvalSetting.getRejectTrigger());
        workflowReq.setReturnTrigger(approvalSetting.getReturnTrigger());
        workflowReq.setCancelTrigger(approvalSetting.getCancelTrigger());

        BaseResult<PcsReModelVo> result = enable ? pcsReModelService.saveAndDeploy(workflowReq) : pcsReModelService.save(workflowReq);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> clearWorkflow(Long billId) {
        if (Objects.isNull(billId) || Objects.isNull(getCurrentWorkflowModel(billId))) {
            return BaseResult.ofSuccess();
        }
        List<PcsReModel> models = pcsReModelService.listForBill(billId);
        if (models.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        BaseResult<Object> cancelResult = pcsReModelService.cancelAll(billId);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }
        BaseResult<Integer> deleteResult = pcsReModelService.deleteList(models.stream().map(PcsReModel::getId).toList());
        if (!deleteResult.isSuccess()) {
            return BaseResult.ofFail(deleteResult.getCode(), deleteResult.getMsg());
        }
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> clearWorkflowByBillIds(Collection<Long> billIds) {
        if (Objects.isNull(billIds) || billIds.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        List<Long> currentBillIds = billIds.stream().filter(Objects::nonNull).distinct().toList();
        if (currentBillIds.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        List<PcsReModel> modelList = pcsReModelService.list(new LambdaQueryWrapper<PcsReModel>()
                        .in(PcsReModel::getBillId, currentBillIds)
                        .eq(PcsReModel::getOrgId, SecurityUtil.getCurrentOrgId()))
                .stream()
                .filter(Objects::nonNull)
                .toList();
        if (modelList.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        for (Long billId : modelList.stream().map(PcsReModel::getBillId).filter(Objects::nonNull).distinct().toList()) {
            BaseResult<Object> clearResult = clearWorkflow(billId);
            if (!clearResult.isSuccess()) {
                return clearResult;
            }
        }
        return BaseResult.ofSuccess();
    }

    private PcsReModel getCurrentWorkflowModel(Long historyId) {
        if (Objects.isNull(historyId)) {
            return null;
        }
        return pcsReModelService.listForBill(historyId).stream()
                .max(Comparator.comparing(PcsReModel::getId))
                .orElse(null);
    }

    /**
     * 表单权限命中规则与申请入口保持一致，避免不同入口口径不一致。
     */
    private boolean hasStarterAuth(Long formId, SimpleUserInfo user, List<Long> deptIds, Set<Long> roleIds) {
        return hasFormAuth(formId, AUTH_TYPE_STARTER, user, deptIds, roleIds);
    }

    private boolean hasMaintainerAuth(Long formId, SimpleUserInfo user, Set<Long> maintainerReachUserIds) {
        List<SysCustomFormAuth> authList = sysCustomFormAuthService.list(new LambdaQueryWrapper<SysCustomFormAuth>()
                .eq(SysCustomFormAuth::getOrgId, user.getOrgId())
                .eq(SysCustomFormAuth::getFormId, formId)
                .eq(SysCustomFormAuth::getAuthType, AUTH_TYPE_MAINTAINER));
        Map<Long, Set<Long>> roleUserIdMap = getMaintainerRoleUserIdMap(authList, user.getTenantId());
        return hasMaintainerAuth(authList, maintainerReachUserIds, roleUserIdMap);
    }

    private boolean hasFormAuth(Long formId,
                                Integer authType,
                                SimpleUserInfo user,
                                List<Long> deptIds,
                                Set<Long> roleIds) {
        return hasFormAuth(sysCustomFormAuthService.list(new LambdaQueryWrapper<SysCustomFormAuth>()
                        .eq(SysCustomFormAuth::getOrgId, user.getOrgId())
                        .eq(SysCustomFormAuth::getFormId, formId)
                        .eq(SysCustomFormAuth::getAuthType, authType)),
                user.getUserId(), deptIds, roleIds);
    }

    private boolean hasFormAuth(List<SysCustomFormAuth> authList,
                                Long userId,
                                List<Long> deptIds,
                                Set<Long> roleIds) {
        if (Objects.isNull(authList) || authList.isEmpty()) {
            return false;
        }
        return authList.stream().anyMatch(item -> hitAuth(item, userId, deptIds, roleIds));
    }

    /**
     * 维护者权限仅认用户和角色，避免 DEPT/ALL 误入后放大权限。
     */
    private boolean hasMaintainerAuth(List<SysCustomFormAuth> authList,
                                      Set<Long> maintainerReachUserIds,
                                      Map<Long, Set<Long>> roleUserIdMap) {
        if (Objects.isNull(authList) || authList.isEmpty()
                || Objects.isNull(maintainerReachUserIds) || maintainerReachUserIds.isEmpty()) {
            return false;
        }
        return authList.stream().anyMatch(item -> hitMaintainerAuth(item, maintainerReachUserIds, roleUserIdMap));
    }

    private boolean hitAuth(SysCustomFormAuth auth, Long userId, List<Long> deptIds, Set<Long> roleIds) {
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_ALL)) {
            return true;
        }
        Long authTargetId = auth.getAuthTargetId();
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_USER)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.equals(authTargetId, userId);
        }
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_DEPT)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.nonNull(deptIds) && deptIds.contains(authTargetId);
        }
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_ROLE)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && Objects.nonNull(roleIds) && roleIds.contains(authTargetId);
        }
        return false;
    }

    private boolean hitMaintainerAuth(SysCustomFormAuth auth,
                                      Set<Long> maintainerReachUserIds,
                                      Map<Long, Set<Long>> roleUserIdMap) {
        Long authTargetId = auth.getAuthTargetId();
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_USER)) {
            return JHLongUtil.isNotNullOrZero(authTargetId) && maintainerReachUserIds.contains(authTargetId);
        }
        if (StringUtils.equals(auth.getAuthTargetType(), SCOPE_ROLE)) {
            Set<Long> roleUserIds = Objects.isNull(roleUserIdMap) ? null : roleUserIdMap.get(authTargetId);
            return JHLongUtil.isNotNullOrZero(authTargetId)
                    && Objects.nonNull(roleUserIds)
                    && !Collections.disjoint(roleUserIds, maintainerReachUserIds);
        }
        return false;
    }

    /**
     * 维护权限按“当前用户本人 + 其直属主管链可覆盖的下级”统一判断。
     */
    public Set<Long> getMaintainerReachUserIds(SimpleUserInfo user) {
        Set<Long> maintainerReachUserIds = new HashSet<>();
        if (Objects.isNull(user) || JHLongUtil.isNullOrZero(user.getUserId()) || JHLongUtil.isNullOrZero(user.getOrgId())) {
            return maintainerReachUserIds;
        }
        maintainerReachUserIds.add(user.getUserId());
        Set<Long> subordinateUserIds = sysUserAuthScopeService.getScopeAsDirectionLeaderWithSub(user.getOrgId(), user.getUserId());
        if (Objects.nonNull(subordinateUserIds)) {
            subordinateUserIds.stream()
                    .filter(Objects::nonNull)
                    .forEach(maintainerReachUserIds::add);
        }
        return maintainerReachUserIds;
    }

    /**
     * 角色维护权限需要先展开角色成员，再判断成员是否落在当前用户可覆盖的直属链内。
     */
    private Map<Long, Set<Long>> getMaintainerRoleUserIdMap(List<SysCustomFormAuth> authList, Long tenantId) {
        if (Objects.isNull(authList) || authList.isEmpty()) {
            return new LinkedHashMap<>();
        }
        List<Long> roleIds = authList.stream()
                .filter(item -> StringUtils.equals(item.getAuthTargetType(), SCOPE_ROLE))
                .map(SysCustomFormAuth::getAuthTargetId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return sysUserRoleService.getListByRole(roleIds, tenantId).stream()
                .filter(item -> JHLongUtil.isNotNullOrZero(item.getRoleId()) && JHLongUtil.isNotNullOrZero(item.getUserId()))
                .collect(Collectors.groupingBy(SysUserRole::getRoleId,
                        LinkedHashMap::new,
                        Collectors.mapping(SysUserRole::getUserId, Collectors.toSet())));
    }

    private List<Long> getCurrentDeptIds(Long userId) {
        List<Long> deptIds = sysDeptService.getAffiliationDeptIdsByUserId(userId);
        if (Objects.isNull(deptIds)) {
            return new ArrayList<>();
        }
        return deptIds.stream().filter(Objects::nonNull).distinct().toList();
    }

    private Set<Long> getCurrentRoleIds(SimpleUserInfo user) {
        Set<Long> roleIds = sysUserRoleService.getRoleIdsByUserIdAndOrgId(user.getUserId(), user.getOrgId());
        if (Objects.isNull(roleIds)) {
            return new HashSet<>();
        }
        return roleIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
    }

    private List<Long> normalizeIds(List<Long> ids) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return new ArrayList<>();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private boolean isApprovalSettingMissing(ApprovalSetting approvalSetting) {
        return Objects.isNull(approvalSetting)
                || StringUtils.isBlank(approvalSetting.getBpmn());
    }

    private String normalizeWorkflowName(String formName, String workflowName) {
        return StringUtils.trimToNull(buildWorkflowName(formName, workflowName));
    }

    private String normalizeWorkflowDescription(String formName, String workflowDescription) {
        return StringUtils.trimToNull(buildWorkflowDescription(formName, workflowDescription));
    }

    private String normalizeWorkflowContent(String content) {
        return StringUtils.trimToNull(content);
    }

    private String buildWorkflowName(String formName, String workflowName) {
        if (StringUtils.isNotBlank(workflowName)) {
            return workflowName;
        }
        return StringUtils.isBlank(formName) ? null : formName + "的流程设置";
    }

    private String buildWorkflowDescription(String formName, String workflowDescription) {
        if (StringUtils.isNotBlank(workflowDescription)) {
            return workflowDescription;
        }
        return StringUtils.isBlank(formName) ? null : formName + "的审批设置";
    }

    private static class FormOperationValidationContext {
        private List<Long> formIds;
        private List<SysCustomForm> forms;
        private Map<Long, PcsReModel> latestWorkflowModelMap;
        private BaseResult<Object> errorResult;
    }
}
