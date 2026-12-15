package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionPlanMapper;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlan;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanBudget;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanProvider;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanStaff;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionVisitRecord;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanSubmitRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionDetailRespVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 参展计划 Service。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Slf4j
@Service
public class MarketingExhibitionPlanService extends ServiceImpl<MarketingExhibitionPlanMapper, MarketingExhibitionPlan> {

    public static final int APPROVAL_STATUS_NOT_SUBMITTED = PcsFlowStateEnum.NONE_COMMIT.getCode();
    public static final int APPROVAL_STATUS_AUDITING = PcsFlowStateEnum.PENDING.getCode();
    public static final int APPROVAL_STATUS_APPROVED = PcsFlowStateEnum.AGREED.getCode();
    public static final int APPROVAL_STATUS_REJECTED = PcsFlowStateEnum.REJECTED.getCode();
    public static final int APPROVAL_STATUS_RETURNED = PcsFlowStateEnum.RETURNED.getCode();

    /**
     * 数据权限授权用户ID集合在查询参数 params 中的键名。
     */
    private static final String SCOPE_USER_IDS_PARAM = "scopeUserIds";

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private MarketingExhibitionVisitService visitService;

    @Resource
    private MarketingExhibitionPlanStaffService staffService;

    @Resource
    private MarketingExhibitionPlanBudgetService budgetService;

    @Resource
    private MarketingExhibitionPlanProviderService providerService;

    @Resource
    private MarketingExhibitionSessionService sessionService;

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 参展计划列表统一走 Mapper SQL，数据权限按授权范围集合过滤：
     * 负责人、创建人或参展人员命中集合即可见（参展人员的直属上级经角色数据权限配置包含在集合中）。
     *
     * @param reqVo 查询条件
     * @return 参展计划分页结果
     */
    public Page<MarketingExhibitionPlanPageRespVo> pageQuery(MarketingExhibitionPlanPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setTenantId(user.getTenantId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        fillPlanDataScope(reqVo, user);
        return baseMapper.findPage(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
    }

    /**
     * 查询参展计划负责人漏斗，数据权限口径与分页查询一致。
     *
     * @param reqVo 查询条件
     * @return 负责人漏斗 分页结果
     */
    public Page<UserIdName> ownerFunnel(MarketingExhibitionPlanPageReqVo reqVo) {
        fillPlanDataScope(reqVo, SecurityUtil.getUser());
        return baseMapper.ownerFunnel(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
    }

    /**
     * 计算参展计划数据权限授权用户ID集合并写入查询参数，与 @DataScope 切面同口径。
     * 租户管理员、组织总经理及最大权限（集合含 0）不过滤；空集合表示无权限（SQL 拼接 and false）。
     *
     * @param reqVo 查询条件
     * @param user  当前登录人
     */
    private void fillPlanDataScope(MarketingExhibitionPlanPageReqVo reqVo, SecurityUserInfo user) {
        // 1. 租户管理员、组织总经理不过滤数据（与 DataScopeAspect 同口径）
        if (Boolean.TRUE.equals(user.getIsTenantAdmin()) || user.isOrgGeneralManager()) {
            return;
        }
        // 2. 取 MENU_KEY 请求头中的菜单标识，与切面取值方式一致
        HttpServletRequest request = HuakeSecurityContextHolder.getRequestContext();
        if (Objects.isNull(request)) {
            request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        }
        String menuKey = request.getHeader(CommonConstants.MENU_KEY);
        Set<Long> scopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey);
        // 3. 集合含 0 表示最大权限，不过滤；空集合保留，由 SQL 拼接 and false
        if (scopeUserIds.contains(NumberConstants.LONG_ZERO)) {
            return;
        }
        reqVo.getParams().put(SCOPE_USER_IDS_PARAM, scopeUserIds);
    }

    /**
     * 查询参展计划详情，并回填人员、费用和服务商明细。
     *
     * @param reqVo 详情入参
     * @return 参展计划详情
     */
    public MarketingExhibitionPlanDetailRespVo detail(MarketingExhibitionPlanDetailReqVo reqVo) {
        MarketingExhibitionPlan plan = requirePlan(reqVo.getId());
        MarketingExhibitionPlanDetailRespVo respVo = BeanUtil.copyProperties(toPageResp(plan), MarketingExhibitionPlanDetailRespVo.class);
        respVo.setPlanGoal(plan.getPlanGoal());
        respVo.setBoothNo(plan.getBoothNo());
        respVo.setBoothScale(plan.getBoothScale());
        respVo.setStaffList(listStaff(plan.getId()));
        respVo.setBudgetList(listBudget(plan.getId()));
        respVo.setProviderList(listProvider(plan.getId()));
        MarketingExhibitionSessionDetailRespVo sessionDetailRespVo = sessionService.detailIfExists(plan.getExhibitionSessionId());
        respVo.setSessionDetail(sessionDetailRespVo);
        if (Objects.nonNull(sessionDetailRespVo)) {
            respVo.setExhibitionName(sessionDetailRespVo.getExhibitionName());
        }
        return respVo;
    }

    /**
     * 保存草稿。新增时先分配业务 ID，再通过全局编码规则生成 plan_code。
     *
     * @param reqVo 保存入参
     * @return 保存后的主键和计划编号
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionPlanSaveRespVo saveDraft(MarketingExhibitionPlanSaveReqVo reqVo) {
        validateSave(reqVo);
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        MarketingExhibitionPlan plan = BeanUtil.copyProperties(reqVo, MarketingExhibitionPlan.class);
        plan.setPlanStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        plan.setApprovalStatus(APPROVAL_STATUS_NOT_SUBMITTED);
        plan.setOrgId(user.getOrgId());
        plan.setVersion(Objects.isNull(reqVo.getVersion()) ? 0 : reqVo.getVersion());
        if (BizCommonCheckUtils.isNewOrder(plan.getId())) {
            // 创建人姓名仅在新增时写入，编辑时保留原值。
            plan.setCreateName(user.getRealName());
            Long planId = IdWorker.getId();
            plan.setId(planId);
            plan.setPlanCode(generatePlanCode(planId, user));
            save(plan);
        } else {
            MarketingExhibitionPlan old = requirePlan(reqVo.getId());
            validateCanSavePlan(old);
            disableFinishedProcessIfNeeded(old);
            updateById(plan);
        }
        syncPlanChildren(plan.getId(), reqVo, user);

        MarketingExhibitionPlanSaveRespVo respVo = new MarketingExhibitionPlanSaveRespVo();
        respVo.setId(plan.getId());
        respVo.setPlanCode(plan.getPlanCode());
        return respVo;
    }

    /**
     * 提交参展计划；如果携带保存参数，则先保存草稿再进入提交状态。
     *
     * @param reqVo 提交入参
     * @return 提交后的状态信息
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionPlanSubmitRespVo submit(MarketingExhibitionPlanSaveReqVo reqVo) {
        validateSubmitReq(reqVo);
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        Long planId = reqVo.getId();
        if (BizCommonCheckUtils.isNewOrder(planId)) {
            MarketingExhibitionPlanSaveRespVo saveRespVo = saveDraft(reqVo);
            planId = saveRespVo.getId();
        }

        MarketingExhibitionPlan plan = requirePlan(planId);
        validateCanSubmitPlan(plan);
        disableFinishedProcessIfNeeded(plan);

        // 提交时仍保持业务单为草稿，审批通过后再由回调推进到执行中。
        plan.setInstanceId(reqVo.getInstanceId());
        plan.setPlanStatus(BizOrderStatusEnum.EXECUTE.getValue());
        plan.setApprovalStatus(APPROVAL_STATUS_AUDITING);
        plan.setSubmitBy(user.getUserId());
        plan.setSubmitTime(new Date());
        updateById(plan);

        processOperation.createProcess(getPcsSubmitParam(plan, user))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvalPass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::approvalReject)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::approvalReturn)
                .setStateColumn(MarketingExhibitionPlan::getApprovalStatus)
                .setUserId(user.getUserId())
                .start();

        MarketingExhibitionPlan refreshed = getById(plan.getId());
        return buildSubmitResp(Objects.nonNull(refreshed) ? refreshed : plan);
    }

    /**
     * 删除参展计划。已有拜访记录时阻断，避免悬挂业务数据。
     *
     * @param reqVo 删除入参
     * @return 是否删除成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deletePlan(MarketingExhibitionPlanDeleteReqVo reqVo) {
        MarketingExhibitionPlan plan = requirePlan(reqVo.getId());
        if (!canResubmitApprovalStatus(plan.getApprovalStatus())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_DELETE_STATUS_INVALID);
        }
        long visitCount = visitService.count(new LambdaQueryWrapper<MarketingExhibitionVisitRecord>()
                .eq(MarketingExhibitionVisitRecord::getPlanId, plan.getId()));
        if (visitCount > 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_DELETE_VISIT_EXIST);
        }
        removePlanChildren(plan.getId());
        return removeById(plan.getId());
    }

    /**
     * 审批通过后计划进入执行中；未配置审批流程时也会自动触发该回调。
     *
     * @param planId 参展计划ID
     * @return 流程回调结果
     */
    private PcsBizEventResult approvalPass(Long planId) {
        update(new LambdaUpdateWrapper<MarketingExhibitionPlan>()
                .set(MarketingExhibitionPlan::getPlanStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(MarketingExhibitionPlan::getApprovalStatus, APPROVAL_STATUS_APPROVED)
                .set(MarketingExhibitionPlan::getUpdateTime, new Date())
                .eq(MarketingExhibitionPlan::getId, planId));
        return PcsBizEventResult.success();
    }

    /**
     * 审批驳回后计划回到草稿，允许调整后重新提交。
     *
     * @param planId 参展计划ID
     * @return 流程回调结果
     */
    private PcsBizEventResult approvalReject(Long planId) {
        update(new LambdaUpdateWrapper<MarketingExhibitionPlan>()
                .set(MarketingExhibitionPlan::getPlanStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(MarketingExhibitionPlan::getApprovalStatus, APPROVAL_STATUS_REJECTED)
                .set(MarketingExhibitionPlan::getUpdateTime, new Date())
                .eq(MarketingExhibitionPlan::getId, planId));
        return PcsBizEventResult.success();
    }

    /**
     * 审批退回后计划回到草稿，前端可继续编辑并再次提交。
     *
     * @param planId 参展计划ID
     * @return 流程回调结果
     */
    private PcsBizEventResult approvalReturn(Long planId) {
        update(new LambdaUpdateWrapper<MarketingExhibitionPlan>()
                .set(MarketingExhibitionPlan::getPlanStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(MarketingExhibitionPlan::getApprovalStatus, APPROVAL_STATUS_RETURNED)
                .set(MarketingExhibitionPlan::getUpdateTime, new Date())
                .eq(MarketingExhibitionPlan::getId, planId));
        return PcsBizEventResult.success();
    }

    /**
     * 移动端默认计划兜底：优先使用前端本地记忆计划，无权限或为空时取执行中、已结束一个月内的最近计划。
     *
     * @param selectedPlanId 前端本地选择的计划 ID
     * @return 当前可用计划
     */
    public MarketingExhibitionPlan getVisibleOrDefaultPlan(Long selectedPlanId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(selectedPlanId)) {
            MarketingExhibitionPlan selected = getOne(buildOrgWrapper(user)
                    .eq(MarketingExhibitionPlan::getId, selectedPlanId), false);
            if (Objects.nonNull(selected)) {
                return selected;
            }
        }
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MONTH, -1);
        return getOne(buildOrgWrapper(user)
                .eq(MarketingExhibitionPlan::getPlanStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .ge(MarketingExhibitionPlan::getReturnDate, calendar.getTime())
                .orderByDesc(MarketingExhibitionPlan::getDepartureDate)
                .last("limit 1"), false);
    }

    private String generatePlanCode(Long planId, SimpleUserInfo user) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.MARKETING_EXHIBITION_PLAN,
                BizSourceBillTypeEnum.MARKETING_EXHIBITION_PLAN,
                planId,
                null,
                user.getOrgId(),
                user.getTenantId());
        return sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    private MarketingExhibitionPlan requirePlan(Long id) {
        if (Objects.isNull(id)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_ID_EMPTY);
        }
        MarketingExhibitionPlan plan = getOne(buildOrgWrapper(SecurityUtil.getUser())
                .eq(MarketingExhibitionPlan::getId, id), false);
        if (Objects.isNull(plan)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_NOT_EXIST_OR_NO_PERMISSION);
        }
        return plan;
    }

    private LambdaQueryWrapper<MarketingExhibitionPlan> buildOrgWrapper(SecurityUserInfo user) {
        return new LambdaQueryWrapper<MarketingExhibitionPlan>()
                .eq(MarketingExhibitionPlan::getTenantId, user.getTenantId())
                .eq(MarketingExhibitionPlan::getOrgId, user.getOrgId());
    }

    private void validateSave(MarketingExhibitionPlanSaveReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_SAVE_PARAM_EMPTY);
        }
        if (CharSequenceUtil.isBlank(reqVo.getPlanName())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_NAME_EMPTY);
        }
        if (Objects.isNull(reqVo.getExhibitionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_EMPTY);
        }
        if (Objects.isNull(reqVo.getExhibitionSessionId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SESSION_EMPTY);
        }
        if (Objects.isNull(reqVo.getOwnerUserId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_OWNER_EMPTY);
        }
    }

    private void validateSubmitReq(MarketingExhibitionPlanSaveReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_SUBMIT_PARAM_EMPTY);
        }
        if (Objects.isNull(reqVo.getInstanceId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_INSTANCE_EMPTY);
        }
    }

    private void validateCanSavePlan(MarketingExhibitionPlan plan) {
        if (!canResubmitApprovalStatus(plan.getApprovalStatus())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_SAVE_STATUS_INVALID);
        }
    }

    private void validateCanSubmitPlan(MarketingExhibitionPlan plan) {
        if (!canResubmitApprovalStatus(plan.getApprovalStatus())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_SUBMIT_STATUS_INVALID);
        }
    }

    private boolean canResubmitApprovalStatus(Integer approvalStatus) {
        return Objects.isNull(approvalStatus) || PcsFlowStateEnum.canResubmit(approvalStatus);
    }

    private void disableFinishedProcessIfNeeded(MarketingExhibitionPlan plan) {
        if (Objects.equals(plan.getApprovalStatus(), APPROVAL_STATUS_REJECTED)
                || Objects.equals(plan.getApprovalStatus(), APPROVAL_STATUS_RETURNED)) {
            processOperation.disable(plan.getId());
        }
    }

    private PcsSubmitParam getPcsSubmitParam(MarketingExhibitionPlan plan, SimpleUserInfo user) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(plan.getInstanceId());
        param.setFormId(plan.getId());
        param.setFormCode(plan.getPlanCode());
        param.setBillName(BizSourceBillTypeEnum.MARKETING_EXHIBITION_PLAN.getDesc());
        param.setPreparedBy(Objects.nonNull(plan.getCreateBy()) ? plan.getCreateBy() : user.getUserId());
        param.setPreparedName(CharSequenceUtil.isNotBlank(plan.getCreateName()) ? plan.getCreateName() : user.getRealName());
        param.setDeptId(plan.getOwnerDeptId());
        param.setDeptName(plan.getOwnerDeptName());
        param.setBillDate(plan.getDepartureDate());
        param.setBillType(BizSourceBillTypeEnum.MARKETING_EXHIBITION_PLAN.getValue());
        param.setBizFormData(plan);
        return param;
    }

    private MarketingExhibitionPlanSubmitRespVo buildSubmitResp(MarketingExhibitionPlan plan) {
        MarketingExhibitionPlanSubmitRespVo respVo = new MarketingExhibitionPlanSubmitRespVo();
        respVo.setId(plan.getId());
        respVo.setPlanCode(plan.getPlanCode());
        respVo.setPlanStatus(plan.getPlanStatus());
        respVo.setApprovalStatus(plan.getApprovalStatus());
        return respVo;
    }

    private void syncPlanChildren(Long planId, MarketingExhibitionPlanSaveReqVo reqVo, SimpleUserInfo user) {
        removePlanChildren(planId);
        if (CollUtil.isNotEmpty(reqVo.getStaffList())) {
            staffService.saveBatch(reqVo.getStaffList().stream()
                    .map(item -> buildStaff(planId, item, user))
                    .toList());
        }
        if (CollUtil.isNotEmpty(reqVo.getBudgetList())) {
            budgetService.saveBatch(reqVo.getBudgetList().stream()
                    .map(item -> buildBudget(planId, item, user))
                    .toList());
        }
        if (CollUtil.isNotEmpty(reqVo.getProviderList())) {
            providerService.saveBatch(reqVo.getProviderList().stream()
                    .map(item -> buildProvider(planId, item, user))
                    .toList());
        }
    }

    private void removePlanChildren(Long planId) {
        staffService.remove(new LambdaQueryWrapper<MarketingExhibitionPlanStaff>()
                .eq(MarketingExhibitionPlanStaff::getPlanId, planId));
        budgetService.remove(new LambdaQueryWrapper<MarketingExhibitionPlanBudget>()
                .eq(MarketingExhibitionPlanBudget::getPlanId, planId));
        providerService.remove(new LambdaQueryWrapper<MarketingExhibitionPlanProvider>()
                .eq(MarketingExhibitionPlanProvider::getPlanId, planId));
    }

    private MarketingExhibitionPlanStaff buildStaff(Long planId, MarketingExhibitionPlanStaff staff, SimpleUserInfo user) {
        staff.setId(IdWorker.getId());
        staff.setPlanId(planId);
        staff.setOrgId(user.getOrgId());
        return staff;
    }

    private MarketingExhibitionPlanBudget buildBudget(Long planId, MarketingExhibitionPlanBudget budget, SimpleUserInfo user) {
        budget.setId(IdWorker.getId());
        budget.setPlanId(planId);
        budget.setOrgId(user.getOrgId());
        return budget;
    }

    private MarketingExhibitionPlanProvider buildProvider(Long planId, MarketingExhibitionPlanProvider provider, SimpleUserInfo user) {
        provider.setId(IdWorker.getId());
        provider.setPlanId(planId);
        provider.setOrgId(user.getOrgId());
        return provider;
    }

    private List<MarketingExhibitionPlanStaff> listStaff(Long planId) {
        return staffService.list(new LambdaQueryWrapper<MarketingExhibitionPlanStaff>()
                .eq(MarketingExhibitionPlanStaff::getPlanId, planId));
    }

    private List<MarketingExhibitionPlanBudget> listBudget(Long planId) {
        return budgetService.list(new LambdaQueryWrapper<MarketingExhibitionPlanBudget>()
                .eq(MarketingExhibitionPlanBudget::getPlanId, planId));
    }

    private List<MarketingExhibitionPlanProvider> listProvider(Long planId) {
        return providerService.list(new LambdaQueryWrapper<MarketingExhibitionPlanProvider>()
                .eq(MarketingExhibitionPlanProvider::getPlanId, planId));
    }

    private MarketingExhibitionPlanPageRespVo toPageResp(MarketingExhibitionPlan plan) {
        MarketingExhibitionPlanPageRespVo respVo = BeanUtil.copyProperties(plan, MarketingExhibitionPlanPageRespVo.class);
        respVo.setStaffCount(Math.toIntExact(staffService.count(new LambdaQueryWrapper<MarketingExhibitionPlanStaff>()
                .eq(MarketingExhibitionPlanStaff::getPlanId, plan.getId()))));
        respVo.setVisitCount(Math.toIntExact(visitService.count(new LambdaQueryWrapper<MarketingExhibitionVisitRecord>()
                .eq(MarketingExhibitionVisitRecord::getPlanId, plan.getId()))));
        return respVo;
    }

    /**
     * 删除草稿校验。
     *
     * @param reqVo 删除草稿请求参。
     * @return 校验结果。
     */
    public BaseResult<Boolean> deleteCheck(MarketingExhibitionPlanDeleteReqVo reqVo) {
        MarketingExhibitionPlan plan = requirePlan(reqVo.getId());
        if (!canResubmitApprovalStatus(plan.getApprovalStatus())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_DELETE_STATUS_INVALID);
        }
        long visitCount = visitService.count(new LambdaQueryWrapper<MarketingExhibitionVisitRecord>()
                .eq(MarketingExhibitionVisitRecord::getPlanId, plan.getId())
                .eq(MarketingExhibitionVisitRecord::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (visitCount > 0) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_DELETE_VISIT_EXIST);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 获取计划基础信息。
     *
     * @param id 计划ID。
     * @return 计划基础信息。
     */
    public MarketingExhibitionPlanDetailRespVo getPlanBase(Long id) {
        MarketingExhibitionPlan plan = requirePlan(id);
        MarketingExhibitionPlanDetailRespVo respVo = BeanUtil.copyProperties(toPageResp(plan), MarketingExhibitionPlanDetailRespVo.class);
        respVo.setPlanGoal(plan.getPlanGoal());
        respVo.setBoothNo(plan.getBoothNo());
        respVo.setBoothScale(plan.getBoothScale());
        MarketingExhibitionSessionDetailRespVo sessionDetailRespVo = sessionService.detailIfExists(plan.getExhibitionSessionId());
        respVo.setSessionDetail(sessionDetailRespVo);
        if (Objects.nonNull(sessionDetailRespVo)) {
            respVo.setExhibitionName(sessionDetailRespVo.getExhibitionName());
        }
        return respVo;
    }
}
