package com.huake.erp.hr.service.recruit;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.RecruitPlanMapper;
import com.huake.erp.hr.entity.recruit.RecruitPlanBase;
import com.huake.erp.hr.entity.recruit.RecruitPlanInterviewer;
import com.huake.erp.hr.entity.recruit.RecruitPlanJobInfo;
import com.huake.erp.hr.entity.recruit.RecruitPlanRelatedComment;
import com.huake.erp.hr.enums.recruit.RecruitPlanStatusEnum;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanBaseVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanEditStatusReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanInfoVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanRelatedCommentReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitPlanPageVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitPlanRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysUserCommonService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Slf4j
@Service
public class RecruitPlanService extends ServiceImpl<RecruitPlanMapper, RecruitPlanBase> {

    @Resource
    private RecruitPlanInterviewerService interviewerService;
    @Resource
    private RecruitPlanJobInfoService jobInfoService;
    @Resource
    private RecruitPlanRelatedCommentService relatedCommentService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserCommonService sysUserCommonService;

    /**
     * 分页查询
     *
     * @param reqVo 请求参数
     * @return 分页列表
     */
    public Page<RecruitPlanPageVo> findList(RecruitPlanReqVo reqVo) {
        setParams(reqVo);
        Page<RecruitPlanPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<RecruitPlanPageVo> result = baseMapper.findList(page, reqVo);
        sysUserCommonService.setUserName(result.getRecords(), RecruitPlanPageVo::getCreateBy, RecruitPlanPageVo::setCreateName);
        sysUserCommonService.setUserName(result.getRecords(), RecruitPlanPageVo::getApplicantId, RecruitPlanPageVo::setApplicantName);
        return result;
    }

    /**
     * 新增
     *
     * @param infoVo 计划信息
     * @return 计划id
     */
    @Transactional(rollbackFor = Exception.class)
    public RecruitPlanBase add(RecruitPlanInfoVo infoVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        RecruitPlanBaseVo planBaseVo = infoVo.getPlanBaseVo();
        // 一期变更增加校验
        checkDisableStatus(planBaseVo);

        RecruitPlanBase base = new RecruitPlanBase();
        BeanUtils.copyProperties(planBaseVo, base);
        long id = IdWorker.getId();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.RECRUIT_PLAN,
                BizSourceBillTypeEnum.RECRUIT_PLAN, id, planBaseVo.getCode(), user.getOrgId(), user.getTenantId());
        base.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        base.setOrgId(user.getOrgId());
        base.setCreateName(user.getRealName());
        if (RecruitPlanStatusEnum.UNDER_WAY.getValue().equals(planBaseVo.getStatus())) {
            base.setStartTime(new Date());
        }
        boolean save = save(base);
        if (save) {
            // 面试设置
            interviewSetting(infoVo, base, user);
            // 职位信息
            jobInfo(infoVo, user, base);
            // 富文本附件
            BizFileReq fileReq = infoVo.getFileReq();
            fileReq.setObjId(base.getId());
            sysFileService.updateFileRelated(fileReq);
        }
        return base;
    }

    private static void dataVerifyAndProcessing(RecruitPlanBase planBase, RecruitPlanBaseVo planBaseVo) {
        if (!BizCommonCheckUtils.isEnableApproval(planBaseVo.getInstanceId())) {
            if (!planBaseVo.getStatus().equals(planBase.getStatus())) {
                planBaseVo.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
            }
        } else {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(planBase.getFlowStatus())
                    && !planBaseVo.getStatus().equals(planBase.getStatus())) {
                throw new ServiceException(HrErrorCode.E72405);
            }
        }
        if (RecruitPlanStatusEnum.COMPLETED.getValue().equals(planBaseVo.getStatus())
                && RecruitPlanStatusEnum.UNDER_WAY.getValue().equals(planBase.getStatus())) {
            planBaseVo.setActualEndTime(new Date());
        }
        if (RecruitPlanStatusEnum.NOT_YET_STARTED.getValue().equals(planBase.getStatus())
                && RecruitPlanStatusEnum.UNDER_WAY.getValue().equals(planBaseVo.getStatus())) {
            planBase.setStartTime(new Date());
        }
    }

    private void jobInfo(RecruitPlanInfoVo infoVo, SecurityUserInfo user, RecruitPlanBase base) {
        RecruitPlanJobInfo jobInfo = infoVo.getJobInfo();
        if (Objects.nonNull(jobInfo)) {
            jobInfo.setOrgId(user.getOrgId());
            jobInfo.setRecruitPlanId(base.getId());
            jobInfoService.save(jobInfo);
        }
    }

    private void checkDisableStatus(RecruitPlanBaseVo planBaseVo) {
        // 校验部门是否被禁用
        SysDept dept = sysDeptService.getById(planBaseVo.getApplicantDeptId());
        if (Objects.nonNull(dept) && dept.getDeptStatus().equals(EnableDisableEnum.DISABLE.getValue())) {
            throw new ServiceException(HrErrorCode.E72401);
        }
        // 校验岗位是否被禁用
        SysPost post = sysPostService.getById(planBaseVo.getPostId());
        if ((Objects.nonNull(dept) && post.getPostStatus().equals(EnableDisableEnum.DISABLE.getValue()))) {
            throw new ServiceException(HrErrorCode.E72402);
        }
        // 校验申请人是否被禁用
        SysUser applicant = sysUserQueryService.selectUserByUserId(planBaseVo.getApplicantId());
        if ((Objects.nonNull(dept) && applicant.getUserStatus().equals(EnableDisableEnum.DISABLE.getValue()))) {
            throw new ServiceException(HrErrorCode.E72403);
        }
        // 校验负责人是否被禁用
        SysUser principal = sysUserQueryService.selectUserByUserId(planBaseVo.getPrincipalId());
        if (Objects.nonNull(principal) && principal.getUserStatus().equals(EnableDisableEnum.DISABLE.getValue())) {
            throw new ServiceException(HrErrorCode.E72404);
        }
    }

    /**
     * 删除
     *
     * @param ids 计划id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
        }

        // 删除计划基本信息
        boolean isSuccess = removeBatchByIds(ids);
        if (isSuccess) {
            // 删除面试设置
            interviewerService.remove(new LambdaQueryWrapper<RecruitPlanInterviewer>()
                    .in(RecruitPlanInterviewer::getRecruitPlanId, ids));
            // 删除职位信息
            jobInfoService.remove(new LambdaQueryWrapper<RecruitPlanJobInfo>()
                    .in(RecruitPlanJobInfo::getRecruitPlanId, ids));
            // 删除相关评论
            relatedCommentService.remove(new LambdaQueryWrapper<RecruitPlanRelatedComment>()
                    .in(RecruitPlanRelatedComment::getRecruitPlanId, ids));
            // 删除附件关联
            sysFileService.deleteFileByObjIds(ids);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long edit(Long id, RecruitPlanInfoVo infoVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        RecruitPlanBase planBase = getPlanBase(id);
        RecruitPlanBaseVo planBaseVo = infoVo.getPlanBaseVo();
        // 一期变更增加校验
        checkDisableStatus(planBaseVo);
        dataVerifyAndProcessing(planBase, planBaseVo);
        BeanUtils.copyProperties(planBaseVo, planBase);
        planBase.setUpdateBy(user.getUserId());
        planBase.setUpdateTime(new Date());
        if (RecruitPlanStatusEnum.UNDER_WAY.getValue().equals(planBaseVo.getStatus())) {
            planBase.setStartTime(new Date());
        }
        boolean isSuccess = updateById(planBase);
        if (isSuccess) {
            // 更新面试设置
            interviewerService.remove(new LambdaQueryWrapper<RecruitPlanInterviewer>()
                    .eq(RecruitPlanInterviewer::getRecruitPlanId, id));
            interviewSetting(infoVo, planBase, user);
            // 更新职位信息
            RecruitPlanJobInfo newJobInfo = infoVo.getJobInfo();
            if (Objects.nonNull(newJobInfo)) {
                RecruitPlanJobInfo oldJobInfo = jobInfoService.getOne(new LambdaQueryWrapper<RecruitPlanJobInfo>()
                        .eq(RecruitPlanJobInfo::getRecruitPlanId, id));
                BeanUtils.copyProperties(newJobInfo, oldJobInfo);
                jobInfoService.updateById(oldJobInfo);
            }
            // 更新文件附件
            BizFileReq fileReq = infoVo.getFileReq();
            fileReq.setObjId(id);
            sysFileService.updateFileRelated(fileReq);
        }
        return id;
    }

    private void interviewSetting(RecruitPlanInfoVo infoVo, RecruitPlanBase base, SecurityUserInfo user) {
        List<RecruitPlanInterviewer> interviewers = infoVo.getInterviewers();
        if (CollUtil.isEmpty(interviewers)) {
            throw new ServiceException(HrErrorCode.E72420);
        }
        interviewers.forEach(i -> {
            i.setRecruitPlanId(base.getId());
            i.setOrgId(user.getOrgId());
        });
        interviewerService.saveBatch(interviewers);
    }

    @NotNull
    private RecruitPlanBase getPlanBase(Long id) {
        RecruitPlanBase planBase = getById(id);
        if (Objects.isNull(planBase)) {
            throw new ServiceException(HrErrorCode.E72406);
        }
        return planBase;
    }

    public RecruitPlanRespVo findById(Long id) {
        RecruitPlanBase planBase = getById(id);
        if (Objects.isNull(planBase)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        RecruitPlanRespVo respVo = new RecruitPlanRespVo();
        respVo.setPlanBaseVo(planBase);
        // 查询面试设置
        List<RecruitPlanInterviewer> interviewers =
                interviewerService.list(new LambdaQueryWrapper<RecruitPlanInterviewer>()
                        .eq(RecruitPlanInterviewer::getRecruitPlanId, id));
        respVo.setInterviewers(interviewers);
        // 查询职位信息
        RecruitPlanJobInfo jobInfo = jobInfoService.getOne(new LambdaQueryWrapper<RecruitPlanJobInfo>()
                .eq(RecruitPlanJobInfo::getRecruitPlanId, id));
        respVo.setJobInfo(jobInfo);
        return respVo;
    }

    public List<RecruitPlanRelatedComment> listByPlanId(Long id) {
        return relatedCommentService.list(new LambdaQueryWrapper<RecruitPlanRelatedComment>()
                .eq(RecruitPlanRelatedComment::getRecruitPlanId, id)
                .orderByDesc(RecruitPlanRelatedComment::getCreateTime));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> comment(RecruitPlanRelatedCommentReqVo reqVo) {
        RecruitPlanRelatedComment relatedComment = new RecruitPlanRelatedComment();
        SecurityUserInfo user = SecurityUtil.getUser();
        BeanUtils.copyProperties(reqVo, relatedComment);
        relatedComment.setOrgId(user.getOrgId());
        relatedComment.setCreateBy(user.getUserId());
        relatedComment.setCreateTime(new Date());
        relatedComment.setCreateName(user.getRealName());
        relatedCommentService.save(relatedComment);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> approve(Long id, RecruitPlanInfoVo infoVo) {
        RecruitPlanBaseVo planBaseVo = infoVo.getPlanBaseVo();
        if (!BizCommonCheckUtils.isEnableApproval(planBaseVo.getInstanceId())) {
            // 未开启审批
            return BaseResult.ofFail(HrErrorCode.APPROVAL_CANNOT_INITIATED_IF_APPROVAL_IS_NOT_ENABLED);
        }
        // 新旧单据处理
        RecruitPlanBase planBase;
        if (BizCommonCheckUtils.isNewOrder(id)) {
            // 新单据不进行保存直接发起审批
            planBase = add(infoVo);
        } else {
            // 先保存再发起审批
            planBase = getPlanBase(id);
            if (!RecruitPlanStatusEnum.NOT_YET_STARTED.getValue().equals(planBase.getStatus())) {
                // 如果不是未开始则不允许发起审批
                throw new ServiceException(HrErrorCode.E72408);
            }
            BizCommonCheckUtils.validateExistingRecordForApproval(planBase.getFlowStatus());
            edit(id, infoVo);
        }
        // 发起审批
        processOperation.createProcess(getPcsSubmitParam(planBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvalPass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::approvalReject)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::approvalReturn)
                .setStateColumn(RecruitPlanBase::getFlowStatus)
                .start();
        return BaseResult.ofSuccess();
    }

    private PcsBizEventResult approvalPass(Long formId) {
        // 更新审批状态
        update(new LambdaUpdateWrapper<RecruitPlanBase>()
                .set(RecruitPlanBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(RecruitPlanBase::getUpdateTime, new Date())
                .eq(RecruitPlanBase::getId, formId));
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approvalReject(Long formId) {
        update(new LambdaUpdateWrapper<RecruitPlanBase>()
                .set(RecruitPlanBase::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(RecruitPlanBase::getUpdateTime, new Date())
                .eq(RecruitPlanBase::getId, formId));
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approvalReturn(Long formId) {
        update(new LambdaUpdateWrapper<RecruitPlanBase>()
                .set(RecruitPlanBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .set(RecruitPlanBase::getUpdateTime, new Date())
                .eq(RecruitPlanBase::getId, formId));
        return PcsBizEventResult.success();
    }

    public BaseResult<Object> cancelApproval(Long id) {
        RecruitPlanBase planBase = getById(id);
        if (ObjectUtil.isNull(planBase)) {
            return BaseResult.ofFail(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 修改审批状态为已取消
        update(new LambdaUpdateWrapper<RecruitPlanBase>()
                .set(RecruitPlanBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(RecruitPlanBase::getId, id));
        return processOperation.cancel(id);
    }

    public BaseResult<List<String>> postFunnel(RecruitPlanReqVo reqVo) {
        setParams(reqVo);
        List<String> funnels = baseMapper.postFunnel(reqVo);
        return BaseResult.ofSuccess(funnels);
    }

    public BaseResult<List<String>> deptFunnel(RecruitPlanReqVo reqVo) {
        setParams(reqVo);
        List<String> funnels = baseMapper.deptFunnel(reqVo);
        return BaseResult.ofSuccess(funnels);
    }

    public BaseResult<Object> updateStatus(RecruitPlanEditStatusReqVo reqVo) {
        RecruitPlanBase planBase = getById(reqVo.getId());
        if (Objects.isNull(planBase)) {
            throw new ServiceException(HrErrorCode.E72409);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 已完成单据不可修改状态
        if (RecruitPlanStatusEnum.COMPLETED.getValue().equals(planBase.getStatus())) {
            throw new ServiceException(HrErrorCode.E72410);
        }

        // 判断是否是创建人及其上级 或 负责人
        List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(planBase.getCreateBy(), planBase.getOrgId());
        superiorIds.add(planBase.getCreateBy());

        if (Objects.nonNull(planBase.getPrincipalId())) {
            superiorIds.add(planBase.getPrincipalId());
        }

        if (!superiorIds.contains(user.getUserId())) {
            return BaseResult.ofSuccess(200, "仅创建人及其上级，或计划负责人可以修改！", Boolean.FALSE);
        }

        LambdaUpdateWrapper<RecruitPlanBase> wrapper = new LambdaUpdateWrapper<>();
        if (BizCommonCheckUtils.isEnableApproval(reqVo.getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(planBase.getFlowStatus())) {
                throw new ServiceException(HrErrorCode.E72411);
            }
        } else {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(planBase.getFlowStatus())) {
                wrapper.set(RecruitPlanBase::getFlowStatus, PcsFlowStateEnum.EMPTY.getCode());
            }
        }
        if (RecruitPlanStatusEnum.COMPLETED.getValue().equals(reqVo.getNewStatus())) {
            wrapper.set(RecruitPlanBase::getActualEndTime, new Date());
        }
        if (RecruitPlanStatusEnum.NOT_YET_STARTED.getValue().equals(reqVo.getOldStatus())
                && RecruitPlanStatusEnum.UNDER_WAY.getValue().equals(reqVo.getNewStatus())) {
            wrapper.set(RecruitPlanBase::getStartTime, new Date());
        }
        wrapper.set(RecruitPlanBase::getStatus, reqVo.getNewStatus())
                .set(RecruitPlanBase::getUpdateTime, new Date())
                .set(RecruitPlanBase::getUpdateBy, user.getUserId())
                .eq(RecruitPlanBase::getId, reqVo.getId());
        update(wrapper);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> delComment(Long id) {
        boolean isSuccess = relatedCommentService.removeById(id);
        if (isSuccess) {
            return BaseResult.ofSuccess();
        }
        log.info("招聘计划评论删除失败，评论id：{}", id);
        return BaseResult.ofFail(CommonErrorCode.DELETION_FAILED);
    }

    public List<RecruitPlanBase> listBySoonOverdue() {
        return baseMapper.listBySoonOverdue();
    }

    public BaseResult<List<SysUser>> applicantNameFunnel(RecruitPlanReqVo reqVo) {
        setParams(reqVo);
        List<SysUser> funnels = baseMapper.applicantNameFunnel(reqVo);
        return BaseResult.ofSuccess(funnels);
    }

    /**
     * 获取提交参数
     *
     * @param planBase 招聘计划
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(RecruitPlanBase planBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(planBase.getInstanceId());
        p.setFormId(planBase.getId());
        p.setFormCode(planBase.getCode());
        p.setPreparedBy(planBase.getCreateBy());
        p.setPreparedName(planBase.getCreateName());
        p.setBillType(BizSourceBillTypeEnum.RECRUIT_PLAN.getValue());
        p.setBizFormData(planBase);
        return p;
    }

    private static final List<Integer> PCS_FLOW_STATUSES = Arrays.asList(
            PcsFlowStateEnum.NONE_COMMIT.getCode(),
            PcsFlowStateEnum.REJECTED.getCode(),
            PcsFlowStateEnum.CANCELED.getCode()
    );

    /**
     * 权限验证方法
     *
     * @param id 待验证的用户ID
     * @return 返回一个布尔值，表示用户是否有权限执行某项操作
     * 返回null可能表示未找到对应的权限信息或用户信息
     */
    public BaseResult<Boolean> editPermissionVerify(Long id) {
        RecruitPlanBase planBase = getById(id);
        if (Objects.isNull(planBase)) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }

        // 单据不是未开始则不允许修改
        if (RecruitPlanStatusEnum.COMPLETED.getValue().equals(planBase.getStatus())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72452);
        }

        // 如果是未开始状态，开启审批流的情况下，只能修改未提交的单据
        if (!PCS_FLOW_STATUSES.contains(planBase.getFlowStatus())) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72453);
        }

        // 判断当前用户是否有修改权限，创建人及其上级
        SecurityUserInfo user = SecurityUtil.getUser();
        // 首先判断是否是负责人
        if (Objects.nonNull(planBase.getPrincipalId()) && planBase.getPrincipalId().equals(user.getUserId())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        // 判断是否是创建人及其上级
        List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(planBase.getCreateBy(), planBase.getOrgId());
        superiorIds.add(planBase.getCreateBy());

        if (superiorIds.contains(user.getUserId())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        } else {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72454);
        }
    }

    /**
     * 删除权限验证
     * 此方法用于执行删除操作前的权限验证，确保当前用户有权进行删除操作
     * 该方法目前尚未实现，需要根据具体业务逻辑添加相应的权限验证代码
     *
     * @param ids 待删除项的ID，用于指定删除的目标
     * @return 返回一个BaseResult<Boolean>对象，表示删除操作是否被允许
     * true表示允许删除，false表示不允许删除
     */
    public BaseResult<Boolean> delPermissionVerify(List<Long> ids) {
        List<RecruitPlanBase> recruitPlanBases = listByIds(ids);
        if (CollUtil.isEmpty(recruitPlanBases)) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST, false);
        }

        List<Integer> statuses = recruitPlanBases.stream().map(RecruitPlanBase::getStatus).toList();

        if (!statuses.contains(RecruitPlanStatusEnum.NOT_YET_STARTED.getValue())
                && (statuses.contains(RecruitPlanStatusEnum.COMPLETED.getValue())
                || statuses.contains(RecruitPlanStatusEnum.PAUSED.getValue())
                || statuses.contains(RecruitPlanStatusEnum.UNDER_WAY.getValue()))) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72455, false);
        }

        boolean isDel = recruitPlanBases.stream().anyMatch(i -> !PcsFlowStateEnum.NONE_COMMIT.getCode().equals(i.getFlowStatus()));
        if (isDel) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72456, false);
        }

        if (statuses.contains(RecruitPlanStatusEnum.NOT_YET_STARTED.getValue())
                && (statuses.contains(RecruitPlanStatusEnum.COMPLETED.getValue())
                || statuses.contains(RecruitPlanStatusEnum.PAUSED.getValue())
                || statuses.contains(RecruitPlanStatusEnum.UNDER_WAY.getValue()))) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72456, false);
        }

        // 判断当前用户是否有修改权限，创建人及其上级
        SecurityUserInfo user = SecurityUtil.getUser();
        // 判断是否是创建人及其上级
        List<Long> creatorIds = recruitPlanBases.stream().map(RecruitPlanBase::getCreateBy).toList();
        for (Long creatorId : creatorIds) {
            List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(creatorId, user.getOrgId());
            superiorIds.add(creatorId);
            if (!superiorIds.contains(user.getUserId())) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(HrErrorCode.E72457, false);
            }
        }

        return BaseResult.ofSuccess(true);
    }

    /**
     * 设置请求参数
     *
     * @param reqVo 请求参数
     */
    private static void setParams(RecruitPlanReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (Objects.isNull(reqVo.getCategoryId())) {
            reqVo.setDeptOrPost(null);
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
    }
}
