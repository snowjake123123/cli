package com.huake.erp.hr.service;

import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;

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
import com.huake.erp.hr.dao.HrEmployeeTransferApplyMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.enums.HrEmployeeEffectStatusEnum;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.event.HrTalkApplySubmittedEvent;
import com.huake.erp.hr.util.ApprovePrintUtil;
import com.huake.erp.hr.vo.req.HrEmployeeTransferPageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeTransferUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRelationApprovePrintVo;
import com.huake.erp.hr.vo.resp.HrEmployeeTransferDetailRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeTransferPrintRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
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
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工调动服务
 *
 * @author lwk
 * @since 2026-05-18
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.EMPLOYEE_TRANSFER, dataCode = "transferApply")
public class HrEmployeeTransferService extends ServiceImpl<HrEmployeeTransferApplyMapper, HrEmployeeTransferApply> implements IBizPrintService {

    @Resource
    private HrEmployeeFileService hrEmployeeFileService;
    @Resource
    private HrEmployeeFileJobService hrEmployeeFileJobService;
    @Resource
    private HrEmployeeFileDeptPostService hrEmployeeFileDeptPostService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;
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
    private SysUserDeptService sysUserDeptService;
    @Resource
    private SysUserService sysUserService;

    public BaseResult<Page<HrEmployeeTransferApply>> page(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrEmployeeTransferApply> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.page(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> applicantFunnel(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.applicantFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> employeeFunnel(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.employeeFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> beforeDeptFunnel(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.beforeDeptFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> afterDeptFunnel(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.afterDeptFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> beforePostFunnel(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.beforePostFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> afterPostFunnel(HrEmployeeTransferPageReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.afterPostFunnel(page, reqVo));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrEmployeeTransferUpsertVo reqVo) {
        HrEmployeeTransferApply apply = saveOrUpdateDraft(reqVo);
        return BaseResult.ofSuccess(apply.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(HrEmployeeTransferUpsertVo reqVo) {
        HrEmployeeTransferApply apply = saveOrUpdateDraft(reqVo);
        validateSubmitApply(apply);
        return submitApply(apply);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, Long instanceId) {
        HrEmployeeTransferApply apply = getApplyOrThrow(id);
        validateSubmitApply(apply);
        apply.setInstanceId(instanceId);
        apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        updateById(apply);
        return submitApply(apply);
    }

    public BaseResult<HrEmployeeTransferDetailRespVo> detail(Long id) {
        HrEmployeeTransferApply apply = getApplyOrThrow(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(apply.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_APPLY_NOT_EXIST);
        }
        HrEmployeeTransferDetailRespVo respVo = new HrEmployeeTransferDetailRespVo();
        respVo.setApply(apply);
        respVo.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_TRANSFER_APPLY.getObjType()));
        return BaseResult.ofSuccess(respVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> withdraw(Long id) {
        HrEmployeeTransferApply apply = getApplyOrThrow(id);
        if (Objects.equals(apply.getEffectStatus(), HrEmployeeEffectStatusEnum.EFFECTED.getVal())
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
        update(new LambdaUpdateWrapper<HrEmployeeTransferApply>()
                .set(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(HrEmployeeTransferApply::getUpdateTime, new Date())
                .eq(HrEmployeeTransferApply::getId, id));
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
        }
        List<HrEmployeeTransferApply> applies = listByIds(ids);
        if (CollUtil.isEmpty(applies)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_RELATION_APPLY_NOT_EXIST);
        }
        for (HrEmployeeTransferApply apply : applies) {
            if (!Objects.equals(apply.getEffectStatus(), HrEmployeeEffectStatusEnum.WAIT_EFFECT.getVal())
                    || !CollUtil.contains(List.of(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.EMPTY.getCode()), apply.getFlowStatus())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
            }
        }
        removeByIds(ids);
        sysFileService.deleteFileByObjIds(ids);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public void effectTransfer(Long applyId, boolean isSendMsg) {
        HrEmployeeTransferApply apply = baseMapper.getById(applyId);
        if (apply == null || !needEffect(apply.getInstanceId(), apply.getFlowStatus(),
                apply.getEffectStatus(), apply.getEffectDate())) {
            return;
        }
        attendancePersonnel.lock(apply.getTenantId(), apply.getOrgId());
        // 组织锁等待期间，重新读取并校验申请实际状态。
        apply = baseMapper.getById(applyId);
        if (apply == null || !needEffect(apply.getInstanceId(), apply.getFlowStatus(),
                apply.getEffectStatus(), apply.getEffectDate())) {
            return;
        }
        try {
            validateEmployee(apply.getEmployeeId(), apply.getAfterDeptId(), apply.getAfterDeptName());
        } catch (ServiceException e) {
            log.warn("员工调动失败，applyId={}", applyId);
            if (isSendMsg) {
                sendMessage(apply);
                return;
            } else {
                throw e;
            }
        }
        apply.setUpdateTime(new Date());
        int updated = baseMapper.updateEffectedById(apply.getId(), apply.getFlowStatus(), apply.getEffectStatus());
        if (updated != 1) {
            log.warn("员工更新调动生效状态失败，applyId={}", applyId);
            // 状态没有成功切换时不能继续改主部门，避免重复生效和错误触发考勤归属调整。
            return;
        }
        List<HrEmployeeFileDeptPost> hrEmployeeFileDeptPosts = hrEmployeeFileDeptPostService.selectDeptPostByMain(apply.getEmployeeId(), true);
        if (CollUtil.isEmpty(hrEmployeeFileDeptPosts)) {
            HrEmployeeFileDeptPost mainDeptPost = new HrEmployeeFileDeptPost();
            mainDeptPost.setId(IdWorker.getId());
            mainDeptPost.setEmployeeId(apply.getEmployeeId());
            mainDeptPost.setDeptId(apply.getAfterDeptId());
            mainDeptPost.setPostId(apply.getAfterPostId());
            mainDeptPost.setIsMain(true);
            mainDeptPost.setOrgId(apply.getOrgId());
            mainDeptPost.setTenantId(apply.getTenantId());
            hrEmployeeFileDeptPostService.insert(mainDeptPost);
        } else {
            HrEmployeeFileDeptPost mainDeptPost = hrEmployeeFileDeptPosts.get(0);
            mainDeptPost.setDeptId(apply.getAfterDeptId());
            mainDeptPost.setPostId(apply.getAfterPostId());
            hrEmployeeFileDeptPostService.updateOne(mainDeptPost);
        }
        attendancePersonnel.refresh(apply.getTenantId(), apply.getOrgId(), List.of(apply.getEmployeeId()));
    }


    public void sendMessage(HrEmployeeTransferApply apply) {
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(apply.getId(), BizSourceBillTypeEnum.EMPLOYEE_TRANSFER.getValue(), apply.getCode(), apply.getCreateBy()));
        // 消息体占位符
        Object[] contentParams = {apply.getCode()};
        MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(apply.getCreateBy()), apply.getTenantId(), apply.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.EMPLOYEE_TRANSFER_EFFECTED_ERROR_MSG, pushParam);
    }

    public List<HrEmployeeTransferApply> listNeedEffect(Date today) {
        return baseMapper.listNeedEffect(today);
    }

    public PcsBizEventResult approvalPass(Long formId) {
        update(new LambdaUpdateWrapper<HrEmployeeTransferApply>()
                .set(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(HrEmployeeTransferApply::getUpdateTime, new Date())
                .eq(HrEmployeeTransferApply::getId, formId));
        HrEmployeeTransferApply apply = getById(formId);
        if (apply != null && needEffect(apply.getInstanceId(), apply.getFlowStatus(), apply.getEffectStatus(), apply.getEffectDate())) {
            effectTransfer(formId, true);
        }
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult approvalReject(Long formId) {
        update(new LambdaUpdateWrapper<HrEmployeeTransferApply>()
                .set(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(HrEmployeeTransferApply::getUpdateTime, new Date())
                .eq(HrEmployeeTransferApply::getId, formId));
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult approvalReturn(Long formId) {
        update(new LambdaUpdateWrapper<HrEmployeeTransferApply>()
                .set(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .set(HrEmployeeTransferApply::getUpdateTime, new Date())
                .eq(HrEmployeeTransferApply::getId, formId));
        return PcsBizEventResult.success();
    }

    public HrEmployeeTransferApply saveOrUpdateDraft(HrEmployeeTransferUpsertVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        HrEmployeeTransferApply apply = reqVo.getId() == null ? new HrEmployeeTransferApply() : getApplyOrThrow(reqVo.getId());
        if (reqVo.getId() != null) {
            if (Objects.equals(apply.getEffectStatus(), HrEmployeeEffectStatusEnum.EFFECTED.getVal())
                    || PcsFlowStateEnum.PENDING.getCode().equals(apply.getFlowStatus())
                    || PcsFlowStateEnum.AGREED.getCode().equals(apply.getFlowStatus())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
            }
        } else {
            apply.setId(IdWorker.getId());
            apply.setCode(codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                    SysRuleBillCodeEnum.EMPLOYEE_TRANSFER, BizSourceBillTypeEnum.EMPLOYEE_TRANSFER, apply.getId(), null, user.getOrgId(), user.getTenantId())));
            apply.setBillDate(reqVo.getBillDate());
            apply.setCreateBy(user.getUserId());
            apply.setCreateName(user.getRealName());
            apply.setCreateTime(new Date());
            apply.setOrgId(user.getOrgId());
            apply.setTenantId(user.getTenantId());
            apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        validateEmployee(reqVo.getEmployeeId(), reqVo.getAfterDeptId(), reqVo.getAfterDeptName());
        checkDuplicate(reqVo.getId(), reqVo.getEmployeeId());
        apply.setEmployeeId(reqVo.getEmployeeId());
        apply.setEmployeeName(reqVo.getEmployeeName());
        apply.setEmployeeType(reqVo.getEmployeeType());
        apply.setTransferType(reqVo.getTransferType());
        apply.setEffectDate(reqVo.getEffectDate());
        apply.setDeptId(reqVo.getDeptId());
        apply.setDeptName(reqVo.getDeptName());
        apply.setPostId(reqVo.getPostId());
        apply.setPostName(reqVo.getPostName());
        apply.setAfterDeptId(reqVo.getAfterDeptId());
        apply.setAfterDeptName(reqVo.getAfterDeptName());
        apply.setAfterPostId(reqVo.getAfterPostId());
        apply.setAfterPostName(reqVo.getAfterPostName());
        apply.setReason(reqVo.getReason());
        apply.setInstanceId(reqVo.getInstanceId());
        if (PcsFlowStateEnum.REJECTED.getCode().equals(apply.getFlowStatus())) {
            apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        apply.setEffectStatus(HrEmployeeEffectStatusEnum.WAIT_EFFECT.getVal());
        apply.setUpdateBy(user.getUserId());
        apply.setUpdateTime(new Date());
        saveOrUpdate(apply);
        saveFiles(reqVo.getFileReqs(), apply.getId());
        return apply;
    }

    public void validateSubmitApply(HrEmployeeTransferApply apply) {
        if (Objects.equals(apply.getEffectStatus(), HrEmployeeEffectStatusEnum.EFFECTED.getVal())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_RELATION_STATUS_ERROR);
        }
        checkDuplicate(apply.getId(), apply.getEmployeeId());
        validateEmployee(apply.getEmployeeId(), apply.getAfterDeptId(), apply.getAfterDeptName());
    }

    public BaseResult<Object> submitApply(HrEmployeeTransferApply apply) {
        if (BizCommonCheckUtils.isEnableApproval(apply.getInstanceId())) {
            BizCommonCheckUtils.validateExistingRecordForApproval(apply.getFlowStatus());
            processOperation.createProcess(buildSubmitParam(apply))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvalPass)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::approvalReject)
                    .addTrigger(PcsHiTriggerEnum.RETURN, this::approvalReturn)
                    .setStateColumn(HrEmployeeTransferApply::getFlowStatus)
                    .setUserId(SecurityUtil.getUser().getUserId())
                    .start();
        } else {
            if (needEffect(apply.getInstanceId(), apply.getFlowStatus(), apply.getEffectStatus(), apply.getEffectDate())) {
                effectTransfer(apply.getId(), false);
            }
            update(new LambdaUpdateWrapper<HrEmployeeTransferApply>()
                    .set(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.EMPTY.getCode())
                    .set(HrEmployeeTransferApply::getUpdateTime, new Date())
                    .eq(HrEmployeeTransferApply::getId, apply.getId()));
        }
        // 重提以本次成功提交时间判断面谈规则启用时间和目标生成日。
        update(new LambdaUpdateWrapper<HrEmployeeTransferApply>()
                .setSql("submit_time = NOW()")
                .eq(HrEmployeeTransferApply::getId, apply.getId()));
        applicationEventPublisher.publishEvent(new HrTalkApplySubmittedEvent(
                HrTalkTriggerApplyEnum.TRANSFER_APPLY.getVal(), apply.getId(), apply.getTenantId()));
        return BaseResult.ofSuccess();
    }

    private void buildPageReq(HrEmployeeTransferPageReqVo reqVo) {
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

    private void validateEmployee(Long employeeId, Long afterDeptId, String afterDeptName) {
        if (employeeId == null) {
            throw new ServiceException(HrErrorCode.E72438);
        }
        HrEmployeeFileBase employeeBase = hrEmployeeFileService.getByEmployeeId(employeeId);
        if (employeeBase == null) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }
        HrEmployeeFileJob job = hrEmployeeFileJobService.getJobByEmployeeId(employeeId);
        if (Objects.nonNull(job) && Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.RESIGNED.getVal())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_ALREADY_EXISTS);
        }
        List<HrEmployeeFileDeptPost> nonMainDeptPosts = hrEmployeeFileDeptPostService.selectDeptPostByMain(employeeId, false);
        if (CollUtil.isNotEmpty(nonMainDeptPosts)) {
            boolean nonMainDeptDuplicate = nonMainDeptPosts.stream().anyMatch(deptPost -> Objects.equals(deptPost.getDeptId(), afterDeptId));
            if (nonMainDeptDuplicate) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_TRANSFER_TARGET_SAME, afterDeptName);
            }
        }
    }

    private void checkDuplicate(Long id, Long employeeId) {
        Long count = duplicateCount(id, employeeId);
        if (count != null && count > 0) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_TRANSFER_DUPLICATE);
        }
    }

    public Long duplicateCount(Long id, Long employeeId) {
        return count(new LambdaQueryWrapper<HrEmployeeTransferApply>()
                .eq(HrEmployeeTransferApply::getEmployeeId, employeeId)
                .eq(HrEmployeeTransferApply::getEffectStatus, HrEmployeeEffectStatusEnum.WAIT_EFFECT.getVal())
                .ne(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .ne(id != null, HrEmployeeTransferApply::getId, id));
    }

    private HrEmployeeTransferApply getApplyOrThrow(Long id) {
        HrEmployeeTransferApply apply = getById(id);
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

    private boolean needEffect(Long instanceId, Integer flowStatus, Integer effectStatus, Date effectDate) {
        return (BizCommonCheckUtils.isNewOrder(instanceId) ? PcsFlowStateEnum.NONE_COMMIT.getCode().equals(flowStatus) : PcsFlowStateEnum.agree(flowStatus))
                && Objects.equals(effectStatus, HrEmployeeEffectStatusEnum.WAIT_EFFECT.getVal())
                && effectDate != null
                && !DateUtil.beginOfDay(effectDate).after(DateUtil.beginOfDay(new Date()));
    }

    private PcsSubmitParam buildSubmitParam(HrEmployeeTransferApply apply) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(apply.getInstanceId());
        param.setFormId(apply.getId());
        param.setFormCode(apply.getCode());
        param.setPreparedBy(apply.getCreateBy());
        param.setPreparedName(apply.getCreateName());
        param.setBillDate(apply.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.EMPLOYEE_TRANSFER.getValue());
        param.setBizFormData(apply);
        return param;
    }

    public Boolean preTransferCheck(Long employeeId) {
        long count = count(new LambdaQueryWrapper<HrEmployeeTransferApply>()
                .eq(HrEmployeeTransferApply::getEmployeeId, employeeId)
                .eq(HrEmployeeTransferApply::getEffectStatus, HrEmployeeEffectStatusEnum.WAIT_EFFECT.getVal())
                .ne(HrEmployeeTransferApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
        if (count > 0) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {

        // 1. 查询基础调动信息
        HrEmployeeTransferApply leaveApply = baseMapper.selectById(orderId);
        if (Objects.isNull(leaveApply)) {
            return new HrEmployeeTransferPrintRespVo();
        }

        // 2. 属性拷贝到打印VO
        HrEmployeeTransferPrintRespVo printRespVo = new HrEmployeeTransferPrintRespVo();
        HrEmployeeTransferPrintRespVo.TransferApplyBase base = new HrEmployeeTransferPrintRespVo.TransferApplyBase();
        BeanUtil.copyProperties(leaveApply, base);

        // 审批状态
        PcsFlowStateEnum flowStateEnum = PcsFlowStateEnum.getByCode(leaveApply.getFlowStatus());
        base.setFlowStatusStr(flowStateEnum == null ? "" : flowStateEnum.getDesc());

        // 3. 设置创建人部门名称
        this.setCreateDeptName(base, leaveApply.getCreateBy());

        printRespVo.setBase(base);
        // 4. 组装审批信息
        // 设置审批信息
        List<HrEmployeeRelationApprovePrintVo> approveList = ApprovePrintUtil.buildApproveList(hiExecutionService, orderId, HrEmployeeRelationApprovePrintVo.class);
        printRespVo.setApproveList(approveList);

        return printRespVo;
    }

    /**
     * 设置创建人部门名称
     */
    private void setCreateDeptName(HrEmployeeTransferPrintRespVo.TransferApplyBase base, Long createBy) {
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
        List<HrEmployeeTransferApply> billBaseList = listByIds(orderIds);
        if (CollUtil.isEmpty(billBaseList)) {
            return result;
        }
        Map<Long, Integer> flowStateMap = Maps.newHashMap();
        for (HrEmployeeTransferApply billBase : billBaseList) {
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
