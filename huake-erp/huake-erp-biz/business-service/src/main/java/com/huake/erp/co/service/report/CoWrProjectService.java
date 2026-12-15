package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrProjectMapper;
import com.huake.erp.co.dao.report.CoWrProjectMemberMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.dao.report.CoWrTemplateFieldMapper;
import com.huake.erp.co.dao.report.CoWrTemplateMapper;
import com.huake.erp.co.dao.report.CoWrTemplateScopeMapper;
import com.huake.erp.co.entity.report.CoWrProject;
import com.huake.erp.co.entity.report.CoWrProjectMember;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrTemplate;
import com.huake.erp.co.entity.report.CoWrTemplateField;
import com.huake.erp.co.entity.report.CoWrTemplateScope;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.enums.report.ProjectApprovalStatusEnum;
import com.huake.erp.co.enums.report.ProjectCategoryEnum;
import com.huake.erp.co.enums.report.ProjectImplStatusEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.service.report.perm.RecordVisibilityService;
import com.huake.erp.co.vo.req.report.CoWrProjectIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectImplStatusReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectPageReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectSaveReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import com.huake.erp.co.vo.resp.report.CoWrFlowOptionRespVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectCountRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectMatchRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectPageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectTemplateRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.co.vo.resp.report.CoWrStatusCountVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplateFieldRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.model.workflow.vo.req.PcsReModelPageV2Vo;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordResp;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.workflow.service.PcsDeProcInstService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.PcsReModelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 工作报告中心-项目方案服务
 * <p>
 * 负责项目方案的列表、保存、提交审批、撤回、删除、复制、详情与实施状态维护；
 * 数据查看权限锚定汇报人/负责人/参与人，数据操作权限锚定汇报人/负责人。
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Slf4j
@Service
public class CoWrProjectService extends ServiceImpl<CoWrProjectMapper, CoWrProject> {

    /**
     * 单例方案名称最大长度
     */
    private static final int TITLE_MAX_LENGTH = 100;

    /**
     * 项目方案单据ID（sys_rule_bill）
     */
    private static final Long PROJECT_PLAN_BILL_ID = 1882000000104L;

    /**
     * 编号前缀
     */
    private static final String CODE_PREFIX = "FA-";

    /**
     * 实施原因最大长度
     */
    private static final int IMPL_REASON_MAX_LENGTH = 500;

    @Resource
    private CoWrProjectMemberMapper coWrProjectMemberMapper;

    @Resource
    private CoWrRuleMapper coWrRuleMapper;

    @Resource
    private CoWrTemplateMapper coWrTemplateMapper;

    @Resource
    private CoWrTemplateScopeMapper coWrTemplateScopeMapper;

    @Resource
    private CoWrTemplateFieldMapper coWrTemplateFieldMapper;

    @Resource
    private RuleMatchEngine ruleMatchEngine;

    @Resource
    private RecordVisibilityService recordVisibilityService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private CoWrLogService coWrLogService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private PcsHiExecutionService pcsHiExecutionService;

    @Resource
    private PcsReModelService pcsReModelService;

    @Resource
    private PcsDeProcInstService pcsDeProcInstService;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private CoWrProjectActivityService coWrProjectActivityService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    public BaseResult<Page<CoWrProjectPageRespVo>> page(CoWrProjectPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        reqVo.setCurrentUserId(simpleUser == null ? null : simpleUser.getUserId());
        if ("TEAM".equals(reqVo.getScope())) {
            reqVo.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
        }
        Page<CoWrProjectPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CoWrProjectPageRespVo> result = baseMapper.page(page, reqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            for (CoWrProjectPageRespVo vo : result.getRecords()) {
                fillPageNames(vo);
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 项目方案列表动态漏斗查询
     *
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(CoWrProjectPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        reqVo.setCurrentUserId(simpleUser == null ? null : simpleUser.getUserId());
        if ("TEAM".equals(reqVo.getScope())) {
            reqVo.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
        }
        Page<CoWrFunnelItemVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnel(page, reqVo));
    }

    /**
     * 左侧分类数量
     *
     * @param reqVo 查询参数
     * @return 数量
     */
    public BaseResult<CoWrProjectCountRespVo> counts(CoWrProjectPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        reqVo.setCurrentUserId(simpleUser == null ? null : simpleUser.getUserId());
        if ("TEAM".equals(reqVo.getScope())) {
            reqVo.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
        }
        CoWrProjectCountRespVo respVo = new CoWrProjectCountRespVo();
        fillApprovalCount(respVo, baseMapper.countByApprovalStatus(reqVo));
        fillImplCount(respVo, baseMapper.countByImplStatus(reqVo));
        Long total = (respVo.getDraftNum() == null ? 0L : respVo.getDraftNum())
                + (respVo.getPendingNum() == null ? 0L : respVo.getPendingNum())
                + (respVo.getApprovedNum() == null ? 0L : respVo.getApprovedNum())
                + (respVo.getRejectedNum() == null ? 0L : respVo.getRejectedNum());
        respVo.setTotalNum(total);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 保存项目方案（新增或修改草稿）
     *
     * @param reqVo 保存参数
     * @return 项目方案ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(CoWrProjectSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "登录信息异常");
        }
        Long orgId = simpleUser.getOrgId();
        if (CharSequenceUtil.isBlank(reqVo.getTitle()) || reqVo.getTitle().length() > TITLE_MAX_LENGTH) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案名称不能为空且不超过100字");
        }
        boolean isNew = JHLongUtil.isNullOrZero(reqVo.getProjectId());
        CoWrProject project;
        if (isNew) {
            project = new CoWrProject();
            project.setOrgId(orgId);
            project.setReporterId(simpleUser.getUserId());
            project.setReporterName(simpleUser.getRealName());
            project.setApprovalStatus(ProjectApprovalStatusEnum.DRAFT.getCode());
            project.setImplStatus(ProjectImplStatusEnum.NOT_START.getCode());
            project.setCode(nextCode(orgId));
        } else {
            project = baseMapper.selectById(reqVo.getProjectId());
            if (project == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案不存在");
            }
            assertCanOperate(project);
            if (!isEditableStatus(project.getApprovalStatus())) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "仅草稿和审批驳回状态可以修改");
            }
        }
        project.setTitle(reqVo.getTitle());
        project.setDeptId(reqVo.getDeptId());
        project.setDeptName(reqVo.getDeptName());
        project.setCategory(reqVo.getCategory());
        project.setOwnerId(reqVo.getOwnerId());
        project.setOwnerName(reqVo.getOwnerName());
        project.setPlanStartDate(reqVo.getPlanStartDate());
        project.setPlanEndDate(reqVo.getPlanEndDate());
        project.setSubmitMode(reqVo.getSubmitMode());
        project.setTemplateId(reqVo.getTemplateId());
        project.setTemplateVersion(resolveTemplateVersion(reqVo.getTemplateId()));
        project.setContentJson(reqVo.getContentJson());
        project.setPrimaryFileId(reqVo.getPrimaryFileId());
        project.setAttachFileIds(joinLongs(reqVo.getAttachFileIds()));
        // 实时匹配最新规则，带出审批流程与文件限制
        CoWrRule rule = ruleMatchEngine.match(simpleUser.getUserId(), ReportTypeEnum.PROJECT_PLAN.getCode());
        if (rule != null) {
            project.setRuleId(rule.getRuleId());
            project.setRuleVersion(rule.getRuleVersion());
            project.setFlowModelId(rule.getFlowModelId());
            project.setFlowModelName(rule.getFlowModelName());
        }
        saveOrUpdate(project);
        replaceMembers(project.getProjectId(), orgId, reqVo.getParticipantIds());
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), project.getProjectId(), project.getTitle(),
                isNew ? "新增" : "修改", "项目方案");
        return BaseResult.ofSuccess(project.getProjectId());
    }

    /**
     * 提交审批
     *
     * @param reqVo 项目方案ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> submit(CoWrProjectIdReqVo reqVo) {
        CoWrProject project = getProject(reqVo.getProjectId());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        assertCanOperate(project);
        // 审批流程「提交人自己」节点绑定流程发起人，非汇报人提交会把该节点错误记在提交人名下
        if (!Objects.equals(simpleUser.getUserId(), project.getReporterId())) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER, "仅汇报人可提交审批");
        }
        if (!isEditableStatus(project.getApprovalStatus())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "仅草稿和审批驳回状态可以提交审批");
        }
        validateBeforeSubmit(project);
        // 提交时实时匹配最新规则并冻结流程
        CoWrRule rule = ruleMatchEngine.match(project.getReporterId(), ReportTypeEnum.PROJECT_PLAN.getCode());
        if (rule != null) {
            project.setRuleId(rule.getRuleId());
            project.setRuleVersion(rule.getRuleVersion());
            project.setFlowModelId(rule.getFlowModelId());
            project.setFlowModelName(rule.getFlowModelName());
        }
        if (JHLongUtil.isNullOrZero(project.getFlowModelId())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "未匹配到项目方案审批流程，请联系管理员配置规则");
        }
        // 绑定的审批流程必须存在启用中的部署实例，否则流程推进阶段会因流程定义不可用报内部异常
        PcsDeProcInst procInst = pcsDeProcInstService.getByModelId(project.getFlowModelId(), simpleUser.getOrgId());
        if (procInst == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR,
                    "绑定的审批流程未部署或已停用，请在规则设置中重新选择审批流程后提交");
        }
        // 驳回后重新提交前先收口旧流程实例：遗留的审批拒绝/审核通过实例会拦截新流程登记
        // （E1003 该单据已提交过），表现为驳回方案无法再次提交
        closePreviousProcess(project.getProjectId());
        project.setSubmitTime(new Date());
        baseMapper.updateById(project);
        PcsSubmitParam param = buildSubmitParam(project);
        Integer flowState = processOperation.createProcess(param)
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::rejected)
                .start();
        ProjectApprovalStatusEnum status = flowState != null && flowState == 0
                ? ProjectApprovalStatusEnum.PENDING : ProjectApprovalStatusEnum.APPROVED;
        project.setApprovalStatus(status.getCode());
        baseMapper.updateById(project);
        coWrProjectActivityService.recordActivity(project, 1, "提交审批");
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), project.getProjectId(), project.getTitle(), "提交审批", null);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 撤回审批
     *
     * @param reqVo 项目方案ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> withdraw(CoWrProjectIdReqVo reqVo) {
        CoWrProject project = getProject(reqVo.getProjectId());
        assertCanOperate(project);
        if (!Objects.equals(project.getApprovalStatus(), ProjectApprovalStatusEnum.PENDING.getCode())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "仅审批中状态可以撤回");
        }
        // 撤回直接取消运行中的流程实例再置回草稿：项目方案流程首节点就是汇报人本人，
        // 工作流不会生成反审核任务，走反审核会报"当前用户不存在反审核任务"，负责人同样无法撤回
        processOperation.cancel(project.getProjectId());
        if (processOperation.existsActiveExecution(project.getProjectId())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "审批流程取消失败，请稍后重试");
        }
        project.setApprovalStatus(ProjectApprovalStatusEnum.DRAFT.getCode());
        baseMapper.updateById(project);
        coWrProjectActivityService.recordActivity(project, 2, "撤回审批");
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), project.getProjectId(), project.getTitle(), "撤回", null);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 删除项目方案
     *
     * @param reqVo 项目方案ID集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(CoWrProjectIdReqVo reqVo) {
        List<Long> projectIds = reqVo.getProjectIds();
        if (CollUtil.isEmpty(projectIds) && JHLongUtil.isNotNullOrZero(reqVo.getProjectId())) {
            projectIds = Collections.singletonList(reqVo.getProjectId());
        }
        if (CollUtil.isEmpty(projectIds)) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        for (Long projectId : projectIds) {
            CoWrProject project = getProject(projectId);
            assertCanOperate(project);
            if (!isEditableStatus(project.getApprovalStatus())) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "仅草稿和审批驳回状态可以删除");
            }
        }
        for (Long projectId : projectIds) {
            CoWrProject project = baseMapper.selectById(projectId);
            coWrProjectMemberMapper.delete(new LambdaQueryWrapper<CoWrProjectMember>()
                    .eq(CoWrProjectMember::getProjectId, projectId));
            removeById(projectId);
            if (project != null) {
                coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), projectId, project.getTitle(), "删除", "项目方案");
            }
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 复制项目方案（生成草稿，重新生成编号）
     *
     * @param reqVo 源项目方案ID
     * @return 新项目方案ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> copy(CoWrProjectIdReqVo reqVo) {
        CoWrProject source = getProject(reqVo.getProjectId());
        if (!canViewProject(source)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrProject copy = new CoWrProject();
        copy.setOrgId(source.getOrgId());
        copy.setCode(nextCode(source.getOrgId()));
        copy.setTitle(source.getTitle());
        copy.setReporterId(simpleUser.getUserId());
        copy.setReporterName(simpleUser.getRealName());
        copy.setDeptId(source.getDeptId());
        copy.setDeptName(source.getDeptName());
        copy.setCategory(source.getCategory());
        copy.setOwnerId(source.getOwnerId());
        copy.setOwnerName(source.getOwnerName());
        copy.setPlanStartDate(source.getPlanStartDate());
        copy.setPlanEndDate(source.getPlanEndDate());
        copy.setSubmitMode(source.getSubmitMode());
        copy.setTemplateId(source.getTemplateId());
        copy.setTemplateVersion(source.getTemplateVersion());
        copy.setContentJson(source.getContentJson());
        copy.setPrimaryFileId(source.getPrimaryFileId());
        copy.setAttachFileIds(source.getAttachFileIds());
        copy.setApprovalStatus(ProjectApprovalStatusEnum.DRAFT.getCode());
        copy.setImplStatus(ProjectImplStatusEnum.NOT_START.getCode());
        save(copy);
        List<CoWrProjectMember> members = selectMembers(source.getProjectId());
        for (CoWrProjectMember member : members) {
            CoWrProjectMember newMember = new CoWrProjectMember();
            newMember.setProjectId(copy.getProjectId());
            newMember.setOrgId(copy.getOrgId());
            newMember.setUserId(member.getUserId());
            newMember.setUserName(member.getUserName());
            newMember.setSortNo(member.getSortNo());
            coWrProjectMemberMapper.insert(newMember);
        }
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), copy.getProjectId(), copy.getTitle(), "复制", "项目方案");
        return BaseResult.ofSuccess(copy.getProjectId());
    }

    /**
     * 详情
     *
     * @param projectId 项目方案ID
     * @return 详情
     */
    public BaseResult<CoWrProjectDetailRespVo> detail(Long projectId) {
        CoWrProject project = getProject(projectId);
        // 审批场景：当前用户为待办审批人时放开数据权限，仅校验审核管理菜单权限（前端控制）
        if (!canViewProject(project) && !isPendingApprover(project)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        CoWrProjectDetailRespVo respVo = new CoWrProjectDetailRespVo();
        respVo.setProjectId(project.getProjectId());
        respVo.setCode(project.getCode());
        respVo.setTitle(project.getTitle());
        respVo.setReporterId(project.getReporterId());
        respVo.setReporterName(project.getReporterName());
        respVo.setDeptId(project.getDeptId());
        respVo.setDeptName(project.getDeptName());
        respVo.setCategory(project.getCategory());
        ProjectCategoryEnum category = ProjectCategoryEnum.of(project.getCategory());
        respVo.setCategoryName(category == null ? null : category.getDesc());
        respVo.setOwnerId(project.getOwnerId());
        respVo.setOwnerName(project.getOwnerName());
        respVo.setPlanStartDate(project.getPlanStartDate());
        respVo.setPlanEndDate(project.getPlanEndDate());
        respVo.setActualStartDate(project.getActualStartDate());
        respVo.setActualEndDate(project.getActualEndDate());
        respVo.setSubmitMode(project.getSubmitMode());
        respVo.setSubmitModeName(Objects.equals(project.getSubmitMode(), 2) ? "文件上传" : "在线填写");
        respVo.setTemplateId(project.getTemplateId());
        respVo.setTemplateVersion(project.getTemplateVersion());
        respVo.setRuleId(project.getRuleId());
        respVo.setRuleVersion(project.getRuleVersion());
        respVo.setFlowModelId(project.getFlowModelId());
        respVo.setFlowModelName(project.getFlowModelName());
        respVo.setApprovalStatus(project.getApprovalStatus());
        ProjectApprovalStatusEnum approvalStatus = ProjectApprovalStatusEnum.of(project.getApprovalStatus());
        respVo.setApprovalStatusName(approvalStatus == null ? null : approvalStatus.getDesc());
        respVo.setImplStatus(project.getImplStatus());
        ProjectImplStatusEnum implStatus = ProjectImplStatusEnum.of(project.getImplStatus());
        respVo.setImplStatusName(implStatus == null ? null : implStatus.getDesc());
        respVo.setContentJson(project.getContentJson());
        respVo.setPrimaryFileId(project.getPrimaryFileId());
        respVo.setSubmitTime(project.getSubmitTime());
        respVo.setApprovalTime(project.getApprovalTime());
        respVo.setImplUpdateTime(project.getImplUpdateTime());
        respVo.setImplReason(project.getImplReason());
        respVo.setCreateTime(project.getCreateTime());
        respVo.setUpdateTime(project.getUpdateTime());
        respVo.setParticipantList(buildParticipants(project.getProjectId()));
        fillFiles(respVo, project);
        fillPermissions(respVo, project);
        if (JHLongUtil.isNotNullOrZero(project.getTemplateId())) {
            respVo.setTemplateName(resolveTemplateName(project.getTemplateId()));
            respVo.setFieldList(buildTemplateFields(project));
        }
        if (JHLongUtil.isNotNullOrZero(project.getRuleId())) {
            CoWrRule rule = coWrRuleMapper.selectById(project.getRuleId());
            respVo.setRuleName(rule == null ? null : rule.getRuleName());
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 更新实施状态（审批通过后）
     *
     * @param reqVo 更新参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateImplStatus(CoWrProjectImplStatusReqVo reqVo) {
        CoWrProject project = getProject(reqVo.getProjectId());
        assertCanOperate(project);
        if (!Objects.equals(project.getApprovalStatus(), ProjectApprovalStatusEnum.APPROVED.getCode())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "审批通过后才能更新实施状态");
        }
        ProjectImplStatusEnum target = ProjectImplStatusEnum.of(reqVo.getImplStatus());
        if (target == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "实施状态不合法");
        }
        if (CharSequenceUtil.isNotBlank(reqVo.getReason()) && reqVo.getReason().length() > IMPL_REASON_MAX_LENGTH) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "操作原因不超过500字");
        }
        Date today = truncateDate(new Date());
        // 按目标状态带出实际起止日期默认值（用户传值优先）
        if (target == ProjectImplStatusEnum.IN_PROGRESS) {
            Date start = reqVo.getActualStartDate() != null ? reqVo.getActualStartDate()
                    : (project.getActualStartDate() != null ? project.getActualStartDate() : today);
            project.setActualStartDate(start);
            project.setActualEndDate(null);
        } else if (target == ProjectImplStatusEnum.COMPLETED || target == ProjectImplStatusEnum.TERMINATED) {
            Date start = reqVo.getActualStartDate() != null ? reqVo.getActualStartDate()
                    : (project.getActualStartDate() != null ? project.getActualStartDate() : today);
            Date end = reqVo.getActualEndDate() != null ? reqVo.getActualEndDate() : today;
            project.setActualStartDate(start);
            project.setActualEndDate(end);
        } else {
            project.setActualStartDate(reqVo.getActualStartDate());
            project.setActualEndDate(reqVo.getActualEndDate());
        }
        project.setImplStatus(target.getCode());
        project.setImplUpdateTime(new Date());
        project.setImplReason(reqVo.getReason());
        baseMapper.updateById(project);
        coWrProjectActivityService.recordActivity(project, 4,
                "更新实施状态为" + target.getDesc() + (CharSequenceUtil.isBlank(reqVo.getReason()) ? "" : "：" + reqVo.getReason()));
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), project.getProjectId(), project.getTitle(),
                "更新实施状态", target.getDesc());
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 审批进度（按操作时间倒序）
     *
     * @param projectId 项目方案ID
     * @return 审批记录
     */
    public BaseResult<List<PcsAppRecordResp>> approvalProgress(Long projectId) {
        CoWrProject project = getProject(projectId);
        if (!canViewProject(project) && !isPendingApprover(project)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        List<PcsAppRecordResp> records = loadApprovalRecords(projectId);
        // 流程首节点为发起人自己时，引擎在提交瞬间自动通过；对业务而言这是「提交审批」动作，
        // 不能显示成审核通过，否则提交后审批进度看起来像已被审批
        records.forEach(record -> {
            if (!Objects.equals(record.getAppResult(), PcsApproveResultEnum.AGREED.getDesc())
                    || !Objects.equals(record.getAppUser(), project.getReporterName())
                    || record.getAppTime() == null || project.getSubmitTime() == null) {
                return;
            }
            if (record.getAppTime().getTime() <= project.getSubmitTime().getTime() + 60000L) {
                record.setAppResult("提交审批");
            }
        });
        // 待审核（尚无审批结果）的行置顶，其余按操作时间倒序，最新进度在上的同时优先展示当前待办环节
        records.sort((left, right) -> {
            boolean leftPending = left.getAppTime() == null;
            boolean rightPending = right.getAppTime() == null;
            if (leftPending != rightPending) {
                return leftPending ? -1 : 1;
            }
            Date leftTime = leftPending ? left.getCreateTime() : left.getAppTime();
            Date rightTime = rightPending ? right.getCreateTime() : right.getAppTime();
            if (leftTime == null && rightTime == null) {
                return 0;
            }
            if (leftTime == null) {
                return 1;
            }
            if (rightTime == null) {
                return -1;
            }
            return rightTime.compareTo(leftTime);
        });
        return BaseResult.ofSuccess(records);
    }

    /**
     * 项目方案规则/模板匹配结果（新增页面初始化）
     *
     * @return 匹配结果
     */
    public BaseResult<CoWrProjectMatchRespVo> match() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrProjectMatchRespVo respVo = new CoWrProjectMatchRespVo();
        if (simpleUser == null) {
            return BaseResult.ofSuccess(respVo);
        }
        CoWrRule rule = ruleMatchEngine.match(simpleUser.getUserId(), ReportTypeEnum.PROJECT_PLAN.getCode());
        if (rule != null) {
            respVo.setRuleId(rule.getRuleId());
            respVo.setRuleName(rule.getRuleName());
            respVo.setRuleVersion(rule.getRuleVersion());
            respVo.setFlowModelId(rule.getFlowModelId());
            respVo.setFlowModelName(rule.getFlowModelName());
            respVo.setSubmitModes(parseInts(rule.getSubmitModes()));
            respVo.setAllowFileTypes(parseStrings(rule.getAllowFileTypes()));
            respVo.setPrimaryFileMaxMb(rule.getPrimaryFileMaxMb());
            respVo.setAttachMaxMb(rule.getAttachMaxMb());
        }
        respVo.setTemplateList(matchTemplates(simpleUser));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 项目方案可绑定的已部署审批流程列表
     *
     * @return 流程下拉项
     */
    public BaseResult<List<CoWrFlowOptionRespVo>> flowList() {
        PcsReModelPageV2Vo pageVo = new PcsReModelPageV2Vo();
        pageVo.setPageNum(1);
        pageVo.setPageSize(200);
        pageVo.setBillId(PROJECT_PLAN_BILL_ID);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user != null) {
            pageVo.setOrgId(user.getOrgId());
        }
        BaseResult<Page<PcsReModelVo>> result = pcsReModelService.pageListV2(pageVo);
        List<CoWrFlowOptionRespVo> options = new ArrayList<>();
        if (result != null && result.getData() != null && CollUtil.isNotEmpty(result.getData().getRecords())) {
            for (PcsReModelVo model : result.getData().getRecords()) {
                if (!Boolean.TRUE.equals(model.getIsEnabled())) {
                    continue;
                }
                CoWrFlowOptionRespVo option = new CoWrFlowOptionRespVo();
                option.setId(model.getId());
                option.setName(model.getName());
                options.add(option);
            }
        }
        return BaseResult.ofSuccess(options);
    }

    /**
     * 审批通过回调
     *
     * @param projectId 项目方案ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long projectId) {
        CoWrProject project = baseMapper.selectById(projectId);
        if (project != null) {
            project.setApprovalStatus(ProjectApprovalStatusEnum.APPROVED.getCode());
            project.setApprovalTime(new Date());
            baseMapper.updateById(project);
            coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), projectId, project.getTitle(), "审批通过", null);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 审批驳回/退回回调
     *
     * @param projectId 项目方案ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long projectId) {
        CoWrProject project = baseMapper.selectById(projectId);
        if (project != null) {
            project.setApprovalStatus(ProjectApprovalStatusEnum.REJECTED.getCode());
            project.setApprovalTime(new Date());
            baseMapper.updateById(project);
            coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), projectId, project.getTitle(), "审批驳回", null);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 重新提交前收口旧流程实例，避免遗留的有效流程拦截新流程登记。
     *
     * <p>审批中的流程直接取消提交；已到终态（审核通过、审批拒绝、审批驳回）无法取消时改走弃用流程；
     * 两者都失败且已无拦截重新提交的有效流程时视为已收口。仍存在有效流程时抛错回滚，
     * 避免单据与流程状态脱节。</p>
     *
     * @param projectId 项目方案ID
     */
    private void closePreviousProcess(Long projectId) {
        if (processOperation.cancel(projectId).isSuccess()
                || processOperation.disable(projectId).isSuccess()) {
            return;
        }
        if (!processOperation.existsActiveExecution(projectId)) {
            return;
        }
        log.error("项目方案重新提交前流程收口失败，projectId={}", projectId);
        throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "原审批流程未收口，请稍后重试");
    }

    /**
     * 构建审批提交参数
     *
     * @param project 项目方案
     * @return 提交参数
     */
    private PcsSubmitParam buildSubmitParam(CoWrProject project) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(project.getFlowModelId());
        param.setFormId(project.getProjectId());
        param.setFormCode(project.getCode());
        param.setBillName(project.getTitle());
        param.setDeptId(project.getDeptId());
        param.setDeptName(project.getDeptName());
        param.setPreparedBy(project.getReporterId());
        param.setPreparedName(project.getReporterName());
        param.setBillDate(new Date());
        param.setBillType(BizSourceBillTypeEnum.PROJECT_PLAN.getValue());
        param.setBizFormData(project);
        return param;
    }

    /**
     * 提交前必填校验
     *
     * @param project 项目方案
     */
    private void validateBeforeSubmit(CoWrProject project) {
        if (CharSequenceUtil.isBlank(project.getTitle())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "请填写项目方案名称");
        }
        if (JHLongUtil.isNullOrZero(project.getDeptId())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "请选择汇报部门。");
        }
        if (project.getCategory() == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "请选择方案分类");
        }
        if (JHLongUtil.isNullOrZero(project.getOwnerId())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "请选择项目负责人");
        }
        if (Objects.equals(project.getSubmitMode(), 2) && JHLongUtil.isNullOrZero(project.getPrimaryFileId())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "文件上传方式请上传主文件");
        }
    }

    /**
     * 校验当前登录人是否具备项目方案操作权限（仅汇报人和负责人，数据权限只影响列表与详情可见性）
     *
     * @param project 项目方案
     */
    private void assertCanOperate(CoWrProject project) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "登录信息异常");
        }
        Long userId = simpleUser.getUserId();
        if (!Objects.equals(userId, project.getReporterId()) && !Objects.equals(userId, project.getOwnerId())) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
    }

    /**
     * 项目方案查看权限（汇报人/负责人/参与人 + 角色数据权限范围）
     *
     * @param project 项目方案
     * @return true-可见
     */
    private boolean canViewProject(CoWrProject project) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || JHLongUtil.isNullOrZero(simpleUser.getUserId())) {
            return false;
        }
        Long userId = simpleUser.getUserId();
        if (Objects.equals(userId, project.getReporterId()) || Objects.equals(userId, project.getOwnerId())) {
            return true;
        }
        Long memberCount = coWrProjectMemberMapper.selectCount(new LambdaQueryWrapper<CoWrProjectMember>()
                .eq(CoWrProjectMember::getProjectId, project.getProjectId())
                .eq(CoWrProjectMember::getUserId, userId));
        if (memberCount != null && memberCount > 0) {
            return true;
        }
        List<Long> authUserIds = recordVisibilityService.currentAuthUserIds();
        return authUserIds.contains(0L) || authUserIds.contains(project.getReporterId())
                || authUserIds.contains(project.getOwnerId());
    }

    /**
     * 当前用户是否为该单据的审批人（待办或已处理）
     *
     * @param project 项目方案
     * @return true-是该单据审批人
     */
    private boolean isPendingApprover(CoWrProject project) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || JHLongUtil.isNullOrZero(simpleUser.getUserId())) {
            return false;
        }
        return baseMapper.countApprover(project.getProjectId(), simpleUser.getUserId()) > 0;
    }

    /**
     * 加载审批记录（工作流查询失败时返回空列表）
     *
     * @param projectId 项目方案ID
     * @return 审批记录
     */
    private List<PcsAppRecordResp> loadApprovalRecords(Long projectId) {
        try {
            BaseResult<List<PcsAppRecordResp>> result = pcsHiExecutionService.getAllAppRecords(projectId);
            if (result == null || CollUtil.isEmpty(result.getData())) {
                return new ArrayList<>();
            }
            return new ArrayList<>(result.getData());
        } catch (Exception e) {
            log.warn("项目方案审批记录查询失败 projectId={}", projectId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 填充列表展示名称
     *
     * @param vo 列表行
     */
    private void fillPageNames(CoWrProjectPageRespVo vo) {
        ProjectApprovalStatusEnum approvalStatus = ProjectApprovalStatusEnum.of(vo.getApprovalStatus());
        vo.setApprovalStatusName(approvalStatus == null ? null : approvalStatus.getDesc());
        ProjectImplStatusEnum implStatus = ProjectImplStatusEnum.of(vo.getImplStatus());
        vo.setImplStatusName(implStatus == null ? null : implStatus.getDesc());
        ProjectCategoryEnum category = ProjectCategoryEnum.of(vo.getCategory());
        vo.setCategoryName(category == null ? null : category.getDesc());
        vo.setSubmitModeName(Objects.equals(vo.getSubmitMode(), 2) ? "文件上传" : "在线填写");
        if (CharSequenceUtil.isBlank(vo.getParticipantNames())) {
            vo.setParticipantNames("—");
        }
    }

    /**
     * 填充审批状态数量
     *
     * @param respVo 数量结果
     * @param counts 分组数量
     */
    private void fillApprovalCount(CoWrProjectCountRespVo respVo, List<CoWrStatusCountVo> counts) {
        Map<Integer, Long> numMap = counts == null ? Collections.emptyMap()
                : counts.stream().collect(Collectors.toMap(CoWrStatusCountVo::getStatus, CoWrStatusCountVo::getNum, (a, b) -> a));
        respVo.setDraftNum(numMap.getOrDefault(ProjectApprovalStatusEnum.DRAFT.getCode(), 0L));
        respVo.setPendingNum(numMap.getOrDefault(ProjectApprovalStatusEnum.PENDING.getCode(), 0L));
        respVo.setApprovedNum(numMap.getOrDefault(ProjectApprovalStatusEnum.APPROVED.getCode(), 0L));
        respVo.setRejectedNum(numMap.getOrDefault(ProjectApprovalStatusEnum.REJECTED.getCode(), 0L));
    }

    /**
     * 填充实施状态数量
     *
     * @param respVo 数量结果
     * @param counts 分组数量
     */
    private void fillImplCount(CoWrProjectCountRespVo respVo, List<CoWrStatusCountVo> counts) {
        Map<Integer, Long> numMap = counts == null ? Collections.emptyMap()
                : counts.stream().collect(Collectors.toMap(CoWrStatusCountVo::getStatus, CoWrStatusCountVo::getNum, (a, b) -> a));
        respVo.setNotStartNum(numMap.getOrDefault(ProjectImplStatusEnum.NOT_START.getCode(), 0L));
        respVo.setInProgressNum(numMap.getOrDefault(ProjectImplStatusEnum.IN_PROGRESS.getCode(), 0L));
        respVo.setCompletedNum(numMap.getOrDefault(ProjectImplStatusEnum.COMPLETED.getCode(), 0L));
        respVo.setTerminatedNum(numMap.getOrDefault(ProjectImplStatusEnum.TERMINATED.getCode(), 0L));
    }

    /**
     * 填充附件信息
     *
     * @param respVo  详情
     * @param project 项目方案
     */
    private void fillFiles(CoWrProjectDetailRespVo respVo, CoWrProject project) {
        List<SysFile> mainFiles = new ArrayList<>();
        if (JHLongUtil.isNotNullOrZero(project.getPrimaryFileId())) {
            SysFile file = sysFileService.getFileByFileId(project.getPrimaryFileId());
            if (file != null) {
                mainFiles.add(file);
            }
        }
        respVo.setMainFiles(mainFiles);
        List<Long> attachFileIds = parseLongs(project.getAttachFileIds());
        respVo.setAttachFiles(CollUtil.isEmpty(attachFileIds) ? Collections.emptyList()
                : sysFileService.selectFileByFileIds(attachFileIds));
    }

    /**
     * 填充按钮权限
     *
     * @param respVo  详情
     * @param project 项目方案
     */
    private void fillPermissions(CoWrProjectDetailRespVo respVo, CoWrProject project) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long userId = simpleUser == null ? null : simpleUser.getUserId();
        boolean ownerSide = Objects.equals(userId, project.getReporterId()) || Objects.equals(userId, project.getOwnerId());
        boolean isReporter = Objects.equals(userId, project.getReporterId());
        boolean editable = ownerSide && isEditableStatus(project.getApprovalStatus());
        respVo.setCanEdit(editable);
        // 提交仅限汇报人，避免审批流程「提交人自己」节点记到非汇报人名下
        respVo.setCanSubmit(isReporter && editable);
        respVo.setCanDelete(editable);
        respVo.setCanWithdraw(ownerSide && Objects.equals(project.getApprovalStatus(), ProjectApprovalStatusEnum.PENDING.getCode()));
        respVo.setCanUpdateImpl(ownerSide && Objects.equals(project.getApprovalStatus(), ProjectApprovalStatusEnum.APPROVED.getCode()));
    }

    /**
     * 查询项目方案（不存在则抛错）
     *
     * @param projectId 项目方案ID
     * @return 项目方案
     */
    private CoWrProject getProject(Long projectId) {
        if (JHLongUtil.isNullOrZero(projectId)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案ID不能为空");
        }
        CoWrProject project = baseMapper.selectById(projectId);
        if (project == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "项目方案不存在");
        }
        return project;
    }

    /**
     * 是否可编辑状态（草稿/审批驳回）
     *
     * @param approvalStatus 审批状态
     * @return true-可编辑
     */
    private boolean isEditableStatus(Integer approvalStatus) {
        return Objects.equals(approvalStatus, ProjectApprovalStatusEnum.DRAFT.getCode())
                || Objects.equals(approvalStatus, ProjectApprovalStatusEnum.REJECTED.getCode());
    }

    /**
     * 生成下一个方案编号 FA-YYMMDD-NNN
     *
     * @param orgId 组织ID
     * @return 编号
     */
    private String nextCode(Long orgId) {
        String datePart = new SimpleDateFormat("yyMMdd").format(new Date());
        String prefix = CODE_PREFIX + datePart + "-";
        String maxCode = baseMapper.selectMaxCode(orgId, prefix);
        int seq = 1;
        if (CharSequenceUtil.isNotBlank(maxCode)) {
            String seqPart = maxCode.substring(prefix.length());
            try {
                seq = Integer.parseInt(seqPart) + 1;
            } catch (NumberFormatException e) {
                seq = 1;
            }
        }
        return prefix + String.format("%03d", seq);
    }

    /**
     * 替换参与人
     *
     * @param projectId      项目方案ID
     * @param orgId          组织ID
     * @param participantIds 参与人ID集合
     */
    private void replaceMembers(Long projectId, Long orgId, List<Long> participantIds) {
        coWrProjectMemberMapper.delete(new LambdaQueryWrapper<CoWrProjectMember>()
                .eq(CoWrProjectMember::getProjectId, projectId));
        if (CollUtil.isEmpty(participantIds)) {
            return;
        }
        Map<Long, SysUser> userMap = loadUsers(participantIds);
        int sort = 1;
        for (Long userId : participantIds) {
            if (JHLongUtil.isNullOrZero(userId)) {
                continue;
            }
            CoWrProjectMember member = new CoWrProjectMember();
            member.setProjectId(projectId);
            member.setOrgId(orgId);
            member.setUserId(userId);
            SysUser user = userMap.get(userId);
            member.setUserName(user == null ? "" : user.getRealName());
            member.setSortNo(sort++);
            coWrProjectMemberMapper.insert(member);
        }
    }

    /**
     * 查询项目参与人
     *
     * @param projectId 项目方案ID
     * @return 参与人集合
     */
    private List<CoWrProjectMember> selectMembers(Long projectId) {
        return coWrProjectMemberMapper.selectList(new LambdaQueryWrapper<CoWrProjectMember>()
                .eq(CoWrProjectMember::getProjectId, projectId)
                .orderByAsc(CoWrProjectMember::getSortNo));
    }

    /**
     * 构建参与人展示数据
     *
     * @param projectId 项目方案ID
     * @return 参与人列表
     */
    private List<CoWrRuleMemberRespVo> buildParticipants(Long projectId) {
        List<CoWrProjectMember> members = selectMembers(projectId);
        if (CollUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        List<CoWrRuleMemberRespVo> result = new ArrayList<>(members.size());
        for (CoWrProjectMember member : members) {
            CoWrRuleMemberRespVo vo = new CoWrRuleMemberRespVo();
            vo.setUserId(member.getUserId());
            vo.setUserName(member.getUserName());
            result.add(vo);
        }
        return result;
    }

    /**
     * 批量查询用户
     *
     * @param userIds 用户ID集合
     * @return 用户 Map
     */
    private Map<Long, SysUser> loadUsers(List<Long> userIds) {
        List<SysUser> users = sysUserMapper.getUserByIds(userIds);
        if (CollUtil.isEmpty(users)) {
            return Collections.emptyMap();
        }
        return users.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity(), (a, b) -> a));
    }

    /**
     * 解析模板版本（优先当前发布版本，草稿模板返回0）
     *
     * @param templateId 模板ID
     * @return 版本
     */
    private Integer resolveTemplateVersion(Long templateId) {
        if (JHLongUtil.isNullOrZero(templateId)) {
            return null;
        }
        CoWrTemplate template = coWrTemplateMapper.selectById(templateId);
        return template == null ? null : template.getCurrentVersion();
    }

    /**
     * 构建项目方案模板字段（按提交时模板版本读取）
     *
     * @param project 项目方案
     * @return 字段列表
     */
    private List<CoWrTemplateFieldRespVo> buildTemplateFields(CoWrProject project) {
        Integer version = project.getTemplateVersion();
        if (version == null || version <= 0) {
            CoWrTemplate template = coWrTemplateMapper.selectById(project.getTemplateId());
            version = template == null ? null : template.getCurrentVersion();
        }
        if (version == null || version <= 0) {
            return Collections.emptyList();
        }
        List<CoWrTemplateField> fields = coWrTemplateFieldMapper.selectByTemplateId(project.getTemplateId(), version);
        if (CollUtil.isEmpty(fields)) {
            return Collections.emptyList();
        }
        List<CoWrTemplateFieldRespVo> result = new ArrayList<>(fields.size());
        for (CoWrTemplateField field : fields) {
            CoWrTemplateFieldRespVo vo = new CoWrTemplateFieldRespVo();
            vo.setFieldId(field.getFieldId());
            vo.setFieldKey(field.getFieldKey());
            vo.setFieldLabel(field.getFieldLabel());
            vo.setFieldType(field.getFieldType());
            vo.setRequiredFlag(field.getRequiredFlag());
            vo.setSortNo(field.getSortNo());
            vo.setOptionsJson(field.getOptionsJson());
            vo.setUnit(field.getUnit());
            vo.setMaxLength(field.getMaxLength());
            result.add(vo);
        }
        return result;
    }

    /**
     * 模板名称
     *
     * @param templateId 模板ID
     * @return 名称
     */
    private String resolveTemplateName(Long templateId) {
        CoWrTemplate template = coWrTemplateMapper.selectById(templateId);
        return template == null ? null : template.getTemplateName();
    }

    /**
     * 匹配当前登录人可用的项目方案模板（仅启用且已发布，按四类适用范围并集匹配）
     *
     * @param simpleUser 当前登录人
     * @return 模板列表
     */
    private List<CoWrProjectTemplateRespVo> matchTemplates(SimpleUserInfo simpleUser) {
        List<CoWrTemplate> templates = coWrTemplateMapper.selectEnabledTemplate(simpleUser.getOrgId(),
                ReportTypeEnum.PROJECT_PLAN.getCode());
        if (CollUtil.isEmpty(templates)) {
            return Collections.emptyList();
        }
        List<Long> templateIds = templates.stream().map(CoWrTemplate::getTemplateId).toList();
        List<CoWrTemplateScope> scopes = coWrTemplateScopeMapper.selectByTemplateIds(templateIds);
        Map<Long, List<CoWrTemplateScope>> scopeMap = scopes == null ? Collections.emptyMap()
                : scopes.stream().collect(Collectors.groupingBy(CoWrTemplateScope::getTemplateId));
        List<CoWrProjectTemplateRespVo> result = new ArrayList<>();
        for (CoWrTemplate template : templates) {
            List<CoWrTemplateScope> templateScopes = scopeMap.get(template.getTemplateId());
            if (CollUtil.isEmpty(templateScopes) || isHitTemplateScope(templateScopes, simpleUser.getUserId(),
                    simpleUser.getOrgId())) {
                CoWrProjectTemplateRespVo vo = new CoWrProjectTemplateRespVo();
                vo.setTemplateId(template.getTemplateId());
                vo.setTemplateName(template.getTemplateName());
                vo.setCurrentVersion(template.getCurrentVersion());
                result.add(vo);
            }
        }
        return result;
    }

    /**
     * 判断汇报人是否命中模板适用范围
     *
     * @param scopes 模板范围
     * @param userId 汇报人ID
     * @param orgId  组织ID
     * @return true-命中
     */
    private boolean isHitTemplateScope(List<CoWrTemplateScope> scopes, Long userId, Long orgId) {
        List<CoWrRuleScopeVo> scopeList = new ArrayList<>(scopes.size());
        for (CoWrTemplateScope scope : scopes) {
            CoWrRuleScopeVo vo = new CoWrRuleScopeVo();
            vo.setScopeType(scope.getScopeType());
            vo.setTargetId(scope.getTargetId());
            vo.setTargetName(scope.getTargetName());
            scopeList.add(vo);
        }
        return ruleMatchEngine.hitMembers(scopeList, orgId).stream()
                .anyMatch(member -> Objects.equals(member.getUserId(), userId));
    }

    /**
     * 日期截断到天
     *
     * @param date 日期
     * @return 当天零点
     */
    @SuppressWarnings("deprecation")
    private Date truncateDate(Date date) {
        Date result = new Date(date.getTime());
        result.setHours(0);
        result.setMinutes(0);
        result.setSeconds(0);
        return result;
    }

    /**
     * 集合转逗号串
     *
     * @param list 集合
     * @return 逗号串
     */
    private String joinLongs(List<Long> list) {
        if (CollUtil.isEmpty(list)) {
            // 返回空串而非 null：updateById 默认忽略 null 字段，会导致删除附件不生效
            return "";
        }
        return list.stream().filter(Objects::nonNull).map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * 逗号串转集合
     *
     * @param value 逗号串
     * @return 集合
     */
    private List<Long> parseLongs(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        List<Long> result = new ArrayList<>();
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                try {
                    result.add(Long.valueOf(trimmed));
                } catch (NumberFormatException e) {
                    log.warn("项目方案附件ID解析失败: {}", trimmed);
                }
            }
        }
        return result;
    }

    /**
     * 逗号串转整数集合
     *
     * @param value 逗号串
     * @return 整数集合
     */
    private List<Integer> parseInts(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        List<Integer> result = new ArrayList<>();
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                try {
                    result.add(Integer.valueOf(trimmed));
                } catch (NumberFormatException e) {
                    log.warn("项目方案提交方式解析失败: {}", trimmed);
                }
            }
        }
        return result;
    }

    /**
     * 逗号串转字符串集合
     *
     * @param value 逗号串
     * @return 字符串集合
     */
    private List<String> parseStrings(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
