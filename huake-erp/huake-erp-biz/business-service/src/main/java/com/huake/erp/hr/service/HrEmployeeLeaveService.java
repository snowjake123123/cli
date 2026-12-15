package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.HrEmployeeLeaveApplyMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.entity.HrEmployeeLeaveHandover;
import com.huake.erp.hr.enums.HrEmployeeLeaveStatusEnum;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.event.HrTalkApplySubmittedEvent;
import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;
import com.huake.erp.hr.util.ApprovePrintUtil;
import com.huake.erp.hr.vo.req.HrEmployeeLeavePageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeLeaveUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeLeaveDetailRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeLeavePrintRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRelationApprovePrintVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.util.process.ProcessOperation;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工离职服务
 *
 * @author lwk
 * @since 2026-05-18
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.EMPLOYEE_LEAVE, dataCode = "leaveApply")
public class HrEmployeeLeaveService extends ServiceImpl<HrEmployeeLeaveApplyMapper, HrEmployeeLeaveApply> implements IBizPrintService {

    @Resource
    private HrEmployeeFileService hrEmployeeFileService;
    @Resource
    private HrEmployeeFileJobService hrEmployeeFileJobService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;
    @Resource
    private SysUserDeptService sysUserDeptService;
    @Resource
    private HrEmployeeLeaveHandoverService hrEmployeeLeaveHandoverService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private SysUserService sysUserService;

    public BaseResult<Page<HrEmployeeLeaveApply>> page(HrEmployeeLeavePageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrEmployeeLeaveApply> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.page(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> applicantFunnel(HrEmployeeLeavePageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.applicantFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> employeeFunnel(HrEmployeeLeavePageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.employeeFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> deptFunnel(HrEmployeeLeavePageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.deptFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> postFunnel(HrEmployeeLeavePageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.postFunnel(page, reqVo));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrEmployeeLeaveUpsertVo reqVo) {
        HrEmployeeLeaveApply apply = saveOrUpdateDraft(reqVo);
        return BaseResult.ofSuccess(apply.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(HrEmployeeLeaveUpsertVo reqVo) {
        HrEmployeeLeaveApply apply = saveOrUpdateDraft(reqVo);
        validateSubmitApply(apply);
        return submitApply(apply);
    }

    /**
     * 提交已有离职草稿，与用户同步离职串行校验员工状态及未完成申请。
     *
     * @param id 离职申请ID
     * @param instanceId 审批实例配置ID
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, Long instanceId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        attendancePersonnel.lock(simpleUser.getTenantId(), simpleUser.getOrgId());
        HrEmployeeLeaveApply apply = getApplyOrThrow(id);
        validateSubmitApply(apply);
        apply.setInstanceId(instanceId);
        apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        updateById(apply);
        return submitApply(apply);
    }

    public BaseResult<HrEmployeeLeaveDetailRespVo> detail(Long id) {
        HrEmployeeLeaveApply apply = getApplyOrThrow(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(apply.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_APPLY_NOT_EXIST);
        }
        HrEmployeeLeaveDetailRespVo respVo = new HrEmployeeLeaveDetailRespVo();
        respVo.setApply(apply);
        respVo.setHandoverList(hrEmployeeLeaveHandoverService.list(new LambdaQueryWrapper<HrEmployeeLeaveHandover>()
                .eq(HrEmployeeLeaveHandover::getLeaveApplyId, id)));
        respVo.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_LEAVE_APPLY.getObjType()));
        return BaseResult.ofSuccess(respVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> withdraw(Long id) {
        HrEmployeeLeaveApply apply = getApplyOrThrow(id);
        if (Objects.equals(apply.getLeaveStatus(), HrEmployeeLeaveStatusEnum.LEFT.getVal())
                || PcsFlowStateEnum.RETURNED.getCode().equals(apply.getFlowStatus())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        if (!CollUtil.contains(List.of(PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()), apply.getFlowStatus())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        // 撤回审批流
        if (ObjectUtil.equals(apply.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                || ObjectUtil.equals(apply.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode())) {
            processOperation.backEnd(id);
            processOperation.disable(id);
        } else if (ObjectUtil.equals(apply.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            processOperation.cancel(id);
        }
        update(new LambdaUpdateWrapper<HrEmployeeLeaveApply>()
                .set(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(HrEmployeeLeaveApply::getUpdateTime, new Date())
                .eq(HrEmployeeLeaveApply::getId, id));
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
        }
        List<HrEmployeeLeaveApply> applies = listByIds(ids);
        if (CollUtil.isEmpty(applies)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_RELATION_APPLY_NOT_EXIST);
        }
        for (HrEmployeeLeaveApply apply : applies) {
            if (!Objects.equals(apply.getLeaveStatus(), HrEmployeeLeaveStatusEnum.WAIT_LEAVE.getVal())
                    || !CollUtil.contains(List.of(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.EMPTY.getCode()), apply.getFlowStatus())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
            }
        }
        removeByIds(ids);
        hrEmployeeLeaveHandoverService.remove(new LambdaQueryWrapper<HrEmployeeLeaveHandover>()
                .in(HrEmployeeLeaveHandover::getLeaveApplyId, ids));
        sysFileService.deleteFileByObjIds(ids);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public void effectLeave(Long applyId) {
        HrEmployeeLeaveApply apply = baseMapper.getById(applyId);
        if (apply == null || !needEffect(apply.getInstanceId(), apply.getFlowStatus(), apply.getLeaveStatus(), apply.getLeaveDate())) {
            return;
        }
        attendancePersonnel.lock(apply.getTenantId(), apply.getOrgId());
        // 等待组锁期间另一事务可能已完成离职，重新核对状态避免重复执行归属变更。
        apply = baseMapper.getById(applyId);
        if (apply == null || !needEffect(apply.getInstanceId(), apply.getFlowStatus(), apply.getLeaveStatus(), apply.getLeaveDate())) {
            return;
        }
        HrEmployeeFileJob job = hrEmployeeFileJobService.getJobByEmployeeId(apply.getEmployeeId());
        if (job == null || job.getEmployeeStatus() == null
                || Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.RESIGNED.getVal())) {
            log.warn("员工离职生效缺少可更新的岗位状态，applyId={}，employeeId={}", applyId, apply.getEmployeeId());
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        int applyUpdated = baseMapper.updateLeaveStatusById(applyId, apply.getFlowStatus(), apply.getLeaveStatus(),
                HrEmployeeLeaveStatusEnum.LEFT.getVal());
        if (applyUpdated != 1) {
            log.info("员工离职申请状态已变化，跳过生效，applyId={}", applyId);
            return;
        }
        int jobUpdated = hrEmployeeFileJobService.updateEmployeeStatus(apply.getEmployeeId(), job.getEmployeeStatus(),
                HrEmploymentStatusEnum.RESIGNED.getVal(), apply.getLeaveDate());
        if (jobUpdated != 1) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        attendancePersonnel.refresh(apply.getTenantId(), apply.getOrgId(), List.of(apply.getEmployeeId()), true);
    }

    public List<HrEmployeeLeaveApply> listNeedEffect(Date today) {
        return baseMapper.listNeedEffect(today);
    }

    public PcsBizEventResult approvalPass(Long formId) {
        update(new LambdaUpdateWrapper<HrEmployeeLeaveApply>()
                .set(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(HrEmployeeLeaveApply::getUpdateTime, new Date())
                .eq(HrEmployeeLeaveApply::getId, formId));
        effectLeave(formId);
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult approvalReject(Long formId) {
        update(new LambdaUpdateWrapper<HrEmployeeLeaveApply>()
                .set(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(HrEmployeeLeaveApply::getUpdateTime, new Date())
                .eq(HrEmployeeLeaveApply::getId, formId));
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult approvalReturn(Long formId) {
        update(new LambdaUpdateWrapper<HrEmployeeLeaveApply>()
                .set(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .set(HrEmployeeLeaveApply::getUpdateTime, new Date())
                .eq(HrEmployeeLeaveApply::getId, formId));
        return PcsBizEventResult.success();
    }

    public HrEmployeeLeaveApply saveOrUpdateDraft(HrEmployeeLeaveUpsertVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 与用户同步离职共用组织锁，防止检查无申请后另一事务又新增或重新提交申请。
        attendancePersonnel.lock(user.getTenantId(), user.getOrgId());
        HrEmployeeLeaveApply apply = reqVo.getId() == null ? new HrEmployeeLeaveApply() : getApplyOrThrow(reqVo.getId());
        if (reqVo.getId() != null) {
            if (Objects.equals(apply.getLeaveStatus(), HrEmployeeLeaveStatusEnum.LEFT.getVal())
                    || PcsFlowStateEnum.PENDING.getCode().equals(apply.getFlowStatus())
                    || PcsFlowStateEnum.AGREED.getCode().equals(apply.getFlowStatus())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
            }
        } else {
            apply.setId(IdWorker.getId());
            apply.setCode(codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                    SysRuleBillCodeEnum.EMPLOYEE_LEAVE, BizSourceBillTypeEnum.EMPLOYEE_LEAVE, apply.getId(), null, user.getOrgId(), user.getTenantId())));
            apply.setBillDate(reqVo.getBillDate());
            apply.setCreateBy(user.getUserId());
            apply.setCreateName(user.getRealName());
            apply.setCreateTime(new Date());
            apply.setOrgId(user.getOrgId());
            apply.setTenantId(user.getTenantId());
            apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        Integer employeeStatus = getAndValidateEmployeeStatus(reqVo.getEmployeeId());
        validateLeaveReq(reqVo);
        checkDuplicate(reqVo.getId(), reqVo.getEmployeeId());
        apply.setEmployeeId(reqVo.getEmployeeId());
        apply.setEmployeeName(reqVo.getEmployeeName());
        apply.setEmployeeType(reqVo.getEmployeeType());
        apply.setEmployeeStatus(employeeStatus);
        apply.setLeaveStatus(HrEmployeeLeaveStatusEnum.WAIT_LEAVE.getVal());
        apply.setLeaveDate(reqVo.getLeaveDate());
        apply.setDeptId(reqVo.getDeptId());
        apply.setDeptName(reqVo.getDeptName());
        apply.setPostId(reqVo.getPostId());
        apply.setPostName(reqVo.getPostName());
        apply.setLeaveReason(reqVo.getLeaveReason());
        apply.setReasonDetail(reqVo.getReasonDetail());
        apply.setRemark(reqVo.getRemark());
        apply.setInstanceId(reqVo.getInstanceId());
        if (PcsFlowStateEnum.REJECTED.getCode().equals(apply.getFlowStatus())) {
            apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        apply.setUpdateBy(user.getUserId());
        apply.setUpdateTime(new Date());
        saveOrUpdate(apply);
        saveHandovers(apply, reqVo.getHandoverEmployeeIds(), user);
        saveFiles(reqVo.getFileReqs(), apply.getId());
        return apply;
    }

    private void validateSubmitApply(HrEmployeeLeaveApply apply) {
        if (Objects.equals(apply.getLeaveStatus(), HrEmployeeLeaveStatusEnum.LEFT.getVal())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        getAndValidateEmployeeStatus(apply.getEmployeeId());
        checkDuplicate(apply.getId(), apply.getEmployeeId());
        List<HrEmployeeLeaveHandover> handovers = hrEmployeeLeaveHandoverService.list(new LambdaQueryWrapper<HrEmployeeLeaveHandover>()
                .eq(HrEmployeeLeaveHandover::getLeaveApplyId, apply.getId()));
        if (CollUtil.isEmpty(handovers)) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_HANDOVER_EMPTY);
        }
        List<Long> handoverEmployeeIds = handovers.stream()
                .map(HrEmployeeLeaveHandover::getHandoverEmployeeId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<HrEmployeeFileBase> handoverEmployees = hrEmployeeFileService.listByIds(handoverEmployeeIds);
        Map<Long, HrEmployeeFileBase> employeeMap = handoverEmployees.stream()
                .collect(Collectors.toMap(HrEmployeeFileBase::getId, item -> item));
        List<HrEmployeeFileJob> jobs = hrEmployeeFileJobService.list(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .in(HrEmployeeFileJob::getEmployeeId, handoverEmployeeIds));
        Map<Long, HrEmployeeFileJob> jobMap = jobs.stream()
                .collect(Collectors.toMap(HrEmployeeFileJob::getEmployeeId, item -> item));
        for (Long handoverEmployeeId : handoverEmployeeIds) {
            if (Objects.equals(handoverEmployeeId, apply.getEmployeeId())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_HANDOVER_SELF);
            }
            HrEmployeeFileBase handoverEmployee = employeeMap.get(handoverEmployeeId);
            HrEmployeeFileJob handoverJob = jobMap.get(handoverEmployeeId);
            if (handoverEmployee == null || handoverJob == null || Objects.equals(handoverJob.getEmployeeStatus(), HrEmploymentStatusEnum.RESIGNED.getVal())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_HANDOVER_STATUS_ERROR);
            }
        }
    }

    public BaseResult<Object> submitApply(HrEmployeeLeaveApply apply) {
        if (BizCommonCheckUtils.isEnableApproval(apply.getInstanceId())) {
            BizCommonCheckUtils.validateExistingRecordForApproval(apply.getFlowStatus());
            processOperation.createProcess(buildSubmitParam(apply))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvalPass)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::approvalReject)
                    .addTrigger(PcsHiTriggerEnum.RETURN, this::approvalReturn)
                    .setStateColumn(HrEmployeeLeaveApply::getFlowStatus)
                    .setUserId(SecurityUtil.getUser().getUserId())
                    .start();
        } else {
            update(new LambdaUpdateWrapper<HrEmployeeLeaveApply>()
                    .set(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.EMPTY.getCode())
                    .set(HrEmployeeLeaveApply::getUpdateTime, new Date())
                    .eq(HrEmployeeLeaveApply::getId, apply.getId()));
            effectLeave(apply.getId());
        }
        // 重提以本次成功提交时间判断面谈规则启用时间和目标生成日。
        update(new LambdaUpdateWrapper<HrEmployeeLeaveApply>()
                .setSql("submit_time = NOW()")
                .eq(HrEmployeeLeaveApply::getId, apply.getId()));
        applicationEventPublisher.publishEvent(new HrTalkApplySubmittedEvent(
                HrTalkTriggerApplyEnum.LEAVE_APPLY.getVal(), apply.getId(), apply.getTenantId()));
        return BaseResult.ofSuccess();
    }

    private void buildPageReq(HrEmployeeLeavePageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
        if (reqVo.getDateType() != null && reqVo.getStartDate() != null) {
            reqVo.setStartDate(DateUtil.beginOfDay(reqVo.getStartDate()));
        }
        if (reqVo.getDateType() != null && reqVo.getEndDate() != null) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    private Integer getAndValidateEmployeeStatus(Long employeeId) {
        HrEmployeeFileBase employeeBase = hrEmployeeFileService.getByEmployeeId(employeeId);
        if (employeeBase == null) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }
        HrEmployeeFileJob job = hrEmployeeFileJobService.getJobByEmployeeId(employeeId);
        if (Objects.nonNull(job) && Objects.equals(HrEmploymentStatusEnum.RESIGNED.getVal(), job.getEmployeeStatus())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_ALREADY_LEFT);
        }
        return job.getEmployeeStatus();
    }

    private void validateLeaveReq(HrEmployeeLeaveUpsertVo reqVo) {
        if (reqVo.getEmployeeId() == null || reqVo.getLeaveDate() == null
                || reqVo.getLeaveReason() == null || reqVo.getReasonDetail() == null) {
            throw new ServiceException(HrErrorCode.E72438);
        }
        if (CollUtil.isEmpty(reqVo.getHandoverEmployeeIds())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_HANDOVER_EMPTY);
        }
        List<HrEmployeeFileBase> handoverEmployees = hrEmployeeFileService.listByIds(reqVo.getHandoverEmployeeIds());
        Map<Long, HrEmployeeFileBase> employeeMap = handoverEmployees.stream().collect(Collectors.toMap(HrEmployeeFileBase::getId, item -> item));
        List<HrEmployeeFileJob> jobs = hrEmployeeFileJobService.list(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .in(HrEmployeeFileJob::getEmployeeId, reqVo.getHandoverEmployeeIds()));
        Map<Long, HrEmployeeFileJob> jobMap = jobs.stream().collect(Collectors.toMap(HrEmployeeFileJob::getEmployeeId, item -> item));
        for (Long handoverEmployeeId : reqVo.getHandoverEmployeeIds()) {
            if (Objects.equals(handoverEmployeeId, reqVo.getEmployeeId())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_HANDOVER_SELF);
            }
            HrEmployeeFileBase handoverEmployee = employeeMap.get(handoverEmployeeId);
            HrEmployeeFileJob handoverJob = jobMap.get(handoverEmployeeId);
            if (handoverEmployee == null || handoverJob == null ||
                    Objects.equals(handoverJob.getEmployeeStatus(), HrEmploymentStatusEnum.RESIGNED.getVal())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_HANDOVER_STATUS_ERROR);
            }
        }
    }

    public void saveHandovers(HrEmployeeLeaveApply apply, List<Long> handoverEmployeeIds, SecurityUserInfo user) {
        hrEmployeeLeaveHandoverService.remove(new LambdaQueryWrapper<HrEmployeeLeaveHandover>()
                .eq(HrEmployeeLeaveHandover::getLeaveApplyId, apply.getId()));
        List<HrEmployeeFileBase> handoverEmployees = hrEmployeeFileService.listByIds(handoverEmployeeIds);
        List<HrEmployeeLeaveHandover> handovers = handoverEmployees.stream().map(item -> {
            HrEmployeeLeaveHandover handover = new HrEmployeeLeaveHandover();
            handover.setId(IdWorker.getId());
            handover.setLeaveApplyId(apply.getId());
            handover.setHandoverEmployeeId(item.getId());
            handover.setHandoverEmployeeName(item.getEmployeeName());
            handover.setOrgId(user.getOrgId());
            handover.setTenantId(user.getTenantId());
            return handover;
        }).toList();
        hrEmployeeLeaveHandoverService.saveBatch(handovers);
    }

    private void checkDuplicate(Long id, Long employeeId) {
        Long count = duplicateCount(id, employeeId);
        if (count != null && count > 0) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_DUPLICATE);
        }
    }

    /**
     * 禁用用户且同步离职前批量校验未完成申请，沿用重复办理的待离职、未被审批拒绝口径。
     * 使用当前读，避免长事务等锁后仍按旧快照漏掉新提交的申请。
     *
     * @param orgId 可信组织ID
     * @param employeeIds 用户关联的员工档案ID
     * @throws ServiceException 任一员工仍有待离职申请时返回员工及申请单号
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void assertNoPendingLeave(Long orgId, Collection<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return;
        }
        List<HrEmployeeLeaveApply> pending = list(new LambdaQueryWrapper<HrEmployeeLeaveApply>()
                .select(HrEmployeeLeaveApply::getId, HrEmployeeLeaveApply::getCode, HrEmployeeLeaveApply::getEmployeeName)
                .eq(HrEmployeeLeaveApply::getOrgId, orgId).in(HrEmployeeLeaveApply::getEmployeeId, employeeIds)
                .eq(HrEmployeeLeaveApply::getLeaveStatus, HrEmployeeLeaveStatusEnum.WAIT_LEAVE.getVal())
                .ne(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .orderByAsc(HrEmployeeLeaveApply::getId).last("FOR SHARE"));
        if (!pending.isEmpty()) {
            HrEmployeeLeaveApply apply = pending.get(0);
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_USER_DISABLE_PENDING_LEAVE,
                    apply.getEmployeeName(), apply.getCode());
        }
    }

    public Long duplicateCount(Long id, Long employeeId) {
        return count(new LambdaQueryWrapper<HrEmployeeLeaveApply>()
                .eq(HrEmployeeLeaveApply::getEmployeeId, employeeId)
                .eq(HrEmployeeLeaveApply::getLeaveStatus, HrEmployeeLeaveStatusEnum.WAIT_LEAVE.getVal())
                .ne(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .ne(id != null, HrEmployeeLeaveApply::getId, id));
    }

    private HrEmployeeLeaveApply getApplyOrThrow(Long id) {
        HrEmployeeLeaveApply apply = getById(id);
        if (apply == null) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_APPLY_NOT_EXIST);
        }
        return apply;
    }

    private void saveFiles(List<BizFileReq> fileReqs, Long objId) {
        if (CollUtil.isEmpty(fileReqs)) {
            return;
        }
        sysFileService.updateFileRelated(fileReqs, objId);
    }

    private boolean needEffect(Long instanceId, Integer flowStatus, Integer leaveStatus, Date leaveDate) {
        return (BizCommonCheckUtils.isNewOrder(instanceId) ? PcsFlowStateEnum.EMPTY.getCode().equals(flowStatus) : PcsFlowStateEnum.agree(flowStatus))
                && Objects.equals(leaveStatus, HrEmployeeLeaveStatusEnum.WAIT_LEAVE.getVal())
                && leaveDate != null
                && !DateUtil.beginOfDay(leaveDate).after(DateUtil.beginOfDay(new Date()));
    }

    private PcsSubmitParam buildSubmitParam(HrEmployeeLeaveApply apply) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(apply.getInstanceId());
        param.setFormId(apply.getId());
        param.setFormCode(apply.getCode());
        param.setPreparedBy(apply.getCreateBy());
        param.setPreparedName(apply.getCreateName());
        param.setBillDate(apply.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.EMPLOYEE_LEAVE.getValue());
        param.setBizFormData(apply);
        return param;
    }

    public Boolean preLeaveCheck(Long employeeId) {
        long count = count(new LambdaQueryWrapper<HrEmployeeLeaveApply>()
                .eq(HrEmployeeLeaveApply::getEmployeeId, employeeId)
                .eq(HrEmployeeLeaveApply::getLeaveStatus, HrEmployeeLeaveStatusEnum.WAIT_LEAVE.getVal())
                .ne(HrEmployeeLeaveApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
        if (count > 0) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        // 1. 查询基础入职信息
        HrEmployeeLeaveApply leaveApply = baseMapper.selectById(orderId);
        if (Objects.isNull(leaveApply)) {
            return new HrEmployeeLeavePrintRespVo();
        }
        // 2. 属性拷贝到打印VO
        HrEmployeeLeavePrintRespVo printRespVo = new HrEmployeeLeavePrintRespVo();
        HrEmployeeLeavePrintRespVo.LeaveApplyBase base = new HrEmployeeLeavePrintRespVo.LeaveApplyBase();
        BeanUtil.copyProperties(leaveApply, base);
        base.setEmployeeStatusStr(Objects.isNull(HrEmploymentStatusEnum.getByVal(leaveApply.getEmployeeStatus())) ?
                "" : HrEmploymentStatusEnum.getByVal(leaveApply.getEmployeeStatus()).getDesc());

        // 审批状态
        PcsFlowStateEnum flowStateEnum = PcsFlowStateEnum.getByCode(leaveApply.getFlowStatus());
        base.setFlowStatusStr(flowStateEnum == null ? "" : flowStateEnum.getDesc());

        // 3. 设置创建人部门名称
        this.setCreateDeptName(base, leaveApply.getCreateBy());

        // 4.工作交接人
        List<HrEmployeeLeaveHandover> leaveHandovers = hrEmployeeLeaveHandoverService.list(new LambdaQueryWrapper<HrEmployeeLeaveHandover>()
                .eq(HrEmployeeLeaveHandover::getLeaveApplyId, orderId));
        base.setHandoversStr(CollUtil.isEmpty(leaveHandovers) ? "" : leaveHandovers.stream()
                .map(HrEmployeeLeaveHandover::getHandoverEmployeeName)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(StrPool.COMMA)));
        printRespVo.setBase(base);
        // 5. 组装审批信息
        // 设置审批信息
        List<HrEmployeeRelationApprovePrintVo> approveList = ApprovePrintUtil.buildApproveList(hiExecutionService, orderId, HrEmployeeRelationApprovePrintVo.class);
        printRespVo.setApproveList(approveList);

        return printRespVo;
    }

    /**
     * 设置创建人部门名称
     */
    private void setCreateDeptName(HrEmployeeLeavePrintRespVo.LeaveApplyBase base, Long createBy) {
        Set<SysDept> deptSet = sysUserDeptService.getDeptByUserIds(Collections.singleton(createBy));
        if (CollUtil.isEmpty(deptSet)) {
            return;
        }

        String createDeptNameStr = deptSet.stream()
                .map(SysDept::getDeptName)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(StrPool.COMMA));
        base.setCreateDeptName(createDeptNameStr);
    }

    /**
     * 获取签名数据
     *
     * @param orderIds 订单id集合
     * @return 签名信息
     */
    @Override
    public Map<String, String> getSignatureMap(List<Long> orderIds) {
        Map<String, String> result = Maps.newHashMap();
        if (CollUtil.isEmpty(orderIds)) {
            return result;
        }
        List<HrEmployeeLeaveApply> billBaseList = listByIds(orderIds);
        if (CollUtil.isEmpty(billBaseList)) {
            return result;
        }
        Map<Long, Integer> flowStateMap = Maps.newHashMap();
        for (HrEmployeeLeaveApply billBase : billBaseList) {
            flowStateMap.put(billBase.getId(), billBase.getFlowStatus());
        }
        Set<Long> userIds = new HashSet<>();
        Map<String, Long> signatureUserMap = Maps.newHashMap();
        for (Long orderId : orderIds) {
            List<PcsAppRecordDetailResp> approveRecords = ApprovePrintUtil.getLastApproveRecords(hiExecutionService, orderId);
            for (int i = NumberConstants.ZERO; i < approveRecords.size(); i++) {
                Long userId = approveRecords.get(i).getAppUserId();
                if (Objects.isNull(userId)) {
                    continue;
                }
                userIds.add(userId);
                signatureUserMap.put(getSignature(i + NumberConstants.ONE), userId);
            }
        }
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }
        Map<Long, String> userSignatureMap = sysUserService.batchGetElectronicSignatureByUserIds(Lists.newArrayList(userIds));
        signatureUserMap.forEach((signatureKey, userId) -> {
            String signaturePath = userSignatureMap.get(userId);
            if (StringUtils.isNotBlank(signaturePath)) {
                result.put(signatureKey, signaturePath);
            }
        });
        return result;
    }

    private String getSignature(Integer signatureIndex) {
        return PrintSignatureConstants.CUSTOM_SIGNATURE
                .concat(String.valueOf(signatureIndex))
                .concat(StrPool.UNDERLINE);
    }
}
