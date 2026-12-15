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
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.hr.dao.HrEmployeeRegularApplyMapper;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeRegularApplyBase;
import com.huake.erp.hr.enums.HrEmployeeOnboardStatusEnum;
import com.huake.erp.hr.enums.HrEmployeeRegularStatusEnum;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.enums.HrTalkTriggerApplyEnum;
import com.huake.erp.hr.event.HrTalkApplySubmittedEvent;
import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;
import com.huake.erp.hr.util.ApprovePrintUtil;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyInsertVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyPageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplySubmitVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyUpdateVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularListSubmitVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularApplyPageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularPrintRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRelationApprovePrintVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.SortVO;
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
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-05-19
 */
@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.EMPLOYEE_REGULAR, dataCode = "regulars")
public class HrEmployeeRegularApplyService extends ServiceImpl<HrEmployeeRegularApplyMapper, HrEmployeeRegularApplyBase>
        implements IBizPrintService {

    @Resource
    private HrEmployeeFileJobService employeeFileJobService;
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
    private SysUserDeptService sysUserDeptService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private SysUserService sysUserService;


    public BaseResult<Page<HrEmployeeRegularApplyPageRespVo>> pageList(HrEmployeeRegularApplyPageReqVo reqVo) {
        Page<HrEmployeeRegularApplyPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        if (ObjectUtil.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }

        // 排序字段转换
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }
        Page<HrEmployeeRegularApplyPageRespVo> pageList = baseMapper.getEmployeeRegularApplyPageList(page, reqVo);
        return BaseResult.ofSuccess(pageList);
    }

    public BaseResult<HrEmployeeRegularApplyBase> saveRegularApply(HrEmployeeRegularApplyInsertVo insertVo) {
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();

        // 转正申请表中不存在该员工的转正申请表（待转正且审核状态不是审核拒绝）
        Long l = baseMapper.selectCount(new LambdaQueryWrapper<HrEmployeeRegularApplyBase>()
                .eq(HrEmployeeRegularApplyBase::getEmployeeId, insertVo.getEmployeeId())
                .eq(HrEmployeeRegularApplyBase::getRegularStatus, HrEmployeeRegularStatusEnum.PENDING_REGULAR.getVal())
                .ne(HrEmployeeRegularApplyBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
        if (l > 0) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_EXIST);
        }

        // 员工档案中员工的状态校验（员工状态必须是试用期）
        Integer employeeStatus = employeeFileJobService.getEmployeeStatusByEmployeeId(insertVo.getEmployeeId());
        if (ObjectUtil.isNull(employeeStatus) || !ObjectUtil.equals(employeeStatus, HrEmploymentStatusEnum.PROBATION.getVal())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_PROBATION_STATUS);
        }

        HrEmployeeRegularApplyBase regularApplyBase = new HrEmployeeRegularApplyBase();
        long regularId = IdWorker.getId();
        regularApplyBase.setId(regularId);
        // 编码生成
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EMPLOYEE_REGULAR, BizSourceBillTypeEnum.EMPLOYEE_REGULAR_APPLY,
                regularApplyBase.getId(), regularApplyBase.getRegularCode(), originalUser.getOrgId(), originalUser.getTenantId());
        regularApplyBase.setRegularCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        regularApplyBase.setBillDate(new Date());
        regularApplyBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        regularApplyBase.setEmployeeId(insertVo.getEmployeeId());
        regularApplyBase.setEmployeeName(insertVo.getEmployeeName());
        regularApplyBase.setRegularStatus(HrEmployeeRegularStatusEnum.PENDING_REGULAR.getVal());
        regularApplyBase.setDeptId(insertVo.getDeptId());
        regularApplyBase.setDeptName(insertVo.getDeptName());
        regularApplyBase.setPostId(insertVo.getPostId());
        regularApplyBase.setPostName(insertVo.getPostName());
        regularApplyBase.setEntryDate(insertVo.getEntryDate());
        regularApplyBase.setPlanRegularDate(insertVo.getPlanRegularDate());
        regularApplyBase.setProbationPeriod(insertVo.getProbationPeriod());
        regularApplyBase.setApplyRegularDate(insertVo.getApplyRegularDate());
        regularApplyBase.setRegularReason(insertVo.getRegularReason());
        regularApplyBase.setEmployeeType(insertVo.getEmployeeType());

        regularApplyBase.setOrgId(originalUser.getOrgId());
        regularApplyBase.setCreateBy(originalUser.getUserId());
        regularApplyBase.setCreateName(originalUser.getRealName());
        baseMapper.insert(regularApplyBase);

        handleFile(insertVo.getFileReqs(), regularId);

        return BaseResult.ofSuccess(regularApplyBase);
    }

    private void handleFile(List<BizFileReq> fileReqs, long regularId) {
        if (CollUtil.isNotEmpty(fileReqs)) {
            for (BizFileReq fileReq : fileReqs) {
                fileReq.setObjId(regularId);
                fileReq.setObjType(FileObjTypeEnum.EMPLOYEE_REGULAR_APPLY.getObjType());
            }
        }
        sysFileService.updateFileRelated(fileReqs);
    }


    public BaseResult<Boolean> regularing(Long employeeId) {
        Long hasRegularing = baseMapper.selectCount(new LambdaQueryWrapper<HrEmployeeRegularApplyBase>()
                .eq(HrEmployeeRegularApplyBase::getEmployeeId, employeeId)
                .eq(HrEmployeeRegularApplyBase::getRegularStatus, HrEmployeeRegularStatusEnum.PENDING_REGULAR.getVal())
                .ne(HrEmployeeRegularApplyBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
        if (hasRegularing > 0) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return BaseResult.ofSuccess(Boolean.FALSE);
    }

    public BaseResult<HrEmployeeRegularApplyDetailRespVo> getRegularApplyDetail(Long id) {
        HrEmployeeRegularApplyBase regularApplyBase = baseMapper.selectById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(regularApplyBase) || !Objects.equals(regularApplyBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_NOT_EXIST);
        }
        HrEmployeeRegularApplyDetailRespVo detailRespVo = new HrEmployeeRegularApplyDetailRespVo();
        BeanUtil.copyProperties(regularApplyBase, detailRespVo);

        // 附件信息
        detailRespVo.setFileReqs(fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_REGULAR_APPLY.getObjType()));
        return BaseResult.ofSuccess(detailRespVo);
    }

    public BaseResult<HrEmployeeRegularApplyBase> updateRegularApply(HrEmployeeRegularApplyUpdateVo updateVo) {
        HrEmployeeRegularApplyBase regularApplyBase = baseMapper.selectById(updateVo.getId());
        if (ObjectUtil.isNull(regularApplyBase)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_NOT_EXIST);
        }
        // 员工状态校验
        Boolean employeeStatusCheck = validateEmployeeStatus(regularApplyBase.getEmployeeId());
        if (Boolean.FALSE.equals(employeeStatusCheck)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_PROBATION_STATUS);
        }
        regularApplyBase.setApplyRegularDate(updateVo.getApplyRegularDate());
        regularApplyBase.setRegularReason(updateVo.getRegularReason());
        // 审核驳回或审批拒绝状态时，保存自动流转为未提交
        if (PcsFlowStateEnum.REJECTED.getCode().equals(regularApplyBase.getFlowStatus())) {
            regularApplyBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        updateById(regularApplyBase);

        // 附件信息
        handleFile(updateVo.getFileReqs(), updateVo.getId());
        return BaseResult.ofSuccess(regularApplyBase);
    }

    public BaseResult<Boolean> listSubmitRegularApply(HrEmployeeRegularListSubmitVo submitVo) {
        Long id = submitVo.getId();
        HrEmployeeRegularApplyBase regularApplyBase = getById(id);
        if (ObjectUtil.isNull(regularApplyBase)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_NOT_EXIST);
        }
        HrEmployeeRegularApplySubmitVo applySubmitVo = new HrEmployeeRegularApplySubmitVo();
        BeanUtil.copyProperties(regularApplyBase, applySubmitVo);
        applySubmitVo.setInstanceId(submitVo.getInstanceId());
        return this.submitRegularApply(applySubmitVo);
    }

    /**
     * 提交转正申请，每次成功提交后刷新面谈触发基准时间。
     *
     * @param submitVo 转正申请提交信息
     * @return 提交结果
     */
    public BaseResult<Boolean> submitRegularApply(HrEmployeeRegularApplySubmitVo submitVo) {
        Long id = submitVo.getId();
        HrEmployeeRegularApplyBase regularApplyBase;
        if (ObjectUtil.isNull(id)) {
            HrEmployeeRegularApplyInsertVo insertVo = new HrEmployeeRegularApplyInsertVo();
            BeanUtil.copyProperties(submitVo, insertVo);
            BaseResult<HrEmployeeRegularApplyBase> insertResult = saveRegularApply(insertVo);
            if (!insertResult.isSuccess()) {
                return BaseResult.ofFail(insertResult.errorCode());
            }
            regularApplyBase = insertResult.getData();
        } else {
            HrEmployeeRegularApplyUpdateVo updateVo = new HrEmployeeRegularApplyUpdateVo();
            updateVo.setId(id);
            updateVo.setRegularReason(submitVo.getRegularReason());
            updateVo.setApplyRegularDate(submitVo.getApplyRegularDate());
            updateVo.setFileReqs(submitVo.getFileReqs());
            BaseResult<HrEmployeeRegularApplyBase> updateResult = updateRegularApply(updateVo);
            if (!updateResult.isSuccess()) {
                return BaseResult.ofFail(updateResult.errorCode());
            }
            regularApplyBase = updateResult.getData();
        }
        regularApplyBase.setInstanceId(submitVo.getInstanceId());
        // 员工状态校验
        Boolean employeeStatusCheck = validateEmployeeStatus(regularApplyBase.getEmployeeId());
        if (Boolean.FALSE.equals(employeeStatusCheck)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_PROBATION_STATUS);
        }
        // 审批状态校验
        BizCommonCheckUtils.validateExistingRecordForApproval(regularApplyBase.getFlowStatus());

        // 启动流程
        Integer flowState = processOperation.createProcess(buildSubmitParam(regularApplyBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::returned)
                .setStateColumn(FmsInvoicingApplication::getFlowState)
                .start();

        // 更新流程状态及本次成功提交时间，重提按本次时间判断面谈生成。
        update(new LambdaUpdateWrapper<>(HrEmployeeRegularApplyBase.class)
                .set(HrEmployeeRegularApplyBase::getFlowStatus, flowState)
                .set(HrEmployeeRegularApplyBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(HrEmployeeRegularApplyBase::getUpdateTime, new Date())
                .setSql("submit_time = NOW()")
                .eq(HrEmployeeRegularApplyBase::getId, regularApplyBase.getId()));

        applicationEventPublisher.publishEvent(new HrTalkApplySubmittedEvent(
                HrTalkTriggerApplyEnum.REGULAR_APPLY.getVal(), regularApplyBase.getId(), regularApplyBase.getTenantId()));

        return BaseResult.ofSuccess();

    }

    private Boolean validateEmployeeStatus(Long employeeId) {
        Integer employeeStatus = employeeFileJobService.getEmployeeStatusByEmployeeId(employeeId);
        if (ObjectUtil.isNull(employeeStatus) || !ObjectUtil.equals(employeeStatus, HrEmploymentStatusEnum.PROBATION.getVal())) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    public PcsBizEventResult rejected(Long formId) {
        HrEmployeeRegularApplyBase regularApplyBase = getById(formId);
        regularApplyBase.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        regularApplyBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        regularApplyBase.setUpdateTime(new Date());
        updateById(regularApplyBase);

        return PcsBizEventResult.success();
    }

    public PcsBizEventResult returned(Long formId) {
        HrEmployeeRegularApplyBase regularApplyBase = getById(formId);
        regularApplyBase.setFlowStatus(PcsFlowStateEnum.RETURNED.getCode());
        regularApplyBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        regularApplyBase.setUpdateTime(new Date());
        updateById(regularApplyBase);

        return PcsBizEventResult.success();
    }

    public PcsBizEventResult approved(Long formId) {
        HrEmployeeRegularApplyBase regularApplyBase = getById(formId);
        boolean due = Objects.equals(regularApplyBase.getRegularStatus(), HrEmployeeRegularStatusEnum.PENDING_REGULAR.getVal())
                && regularApplyBase.getApplyRegularDate() != null
                && !DateUtil.beginOfDay(regularApplyBase.getApplyRegularDate()).after(DateUtil.beginOfDay(new Date()));
        if (due) {
            // 即时生效与定时任务使用同一考勤组织锁，先加锁再更新申请单和档案。
            attendancePersonnel.lock(regularApplyBase.getTenantId(), regularApplyBase.getOrgId());
        }
        regularApplyBase.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        regularApplyBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        regularApplyBase.setUpdateTime(new Date());
        updateById(regularApplyBase);
        // 申请转正日期为当日或之前时，审核通过立即生效（无需等待自动转正定时任务）
        if (due) {
            effectSingleRegular(regularApplyBase);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 单条转正生效：试用期员工置为已转正并回填实际转正日期，申请单置为已转正
     *
     * @param apply 审批通过且申请转正日期已到期的转正申请单
     */
    private void effectSingleRegular(HrEmployeeRegularApplyBase apply) {
        HrEmployeeFileJob job = employeeFileJobService.getOne(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .eq(HrEmployeeFileJob::getEmployeeId, apply.getEmployeeId())
                .eq(HrEmployeeFileJob::getOrgId, apply.getOrgId()).last("FOR SHARE"));
        // 沿用定时转正的状态约束，缺少档案或已退出在职状态的申请保持待处理。
        if (job == null || (!Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.PROBATION.getVal())
                && !Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.REGULAR.getVal()))) {
            log.warn("员工即时转正缺少可生效的岗位状态，applyId={}，employeeId={}", apply.getId(), apply.getEmployeeId());
            return;
        }
        if (Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.PROBATION.getVal())) {
            job.setRegularDate(apply.getApplyRegularDate());
            employeeFileJobService.updateEmployeeRegularBatch(List.of(job));
            attendancePersonnel.refresh(apply.getTenantId(), apply.getOrgId(), List.of(job.getEmployeeId()));
        }
        baseMapper.updateRegularApplyBatch(List.of(apply));
        log.info("【转正立即生效】申请单：{}，员工ID：{}", apply.getRegularCode(), apply.getEmployeeId());
    }

    @NotNull
    private PcsSubmitParam buildSubmitParam(HrEmployeeRegularApplyBase data) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(data.getInstanceId());
        param.setFormId(data.getId());
        param.setFormCode(data.getRegularCode());
        param.setPreparedBy(data.getCreateBy());
        param.setPreparedName(data.getCreateName());
        param.setBillDate(data.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.EMPLOYEE_REGULAR_APPLY.getValue());
        param.setBizFormData(data);
        return param;
    }

    public BaseResult<Boolean> withdrawRegularApply(Long id) {
        HrEmployeeRegularApplyBase regularApplyBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(regularApplyBase)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_NOT_EXIST);
        }
        // 单据状态为待转正，且审批状态不能为 审批驳回
        if (!ObjectUtil.equals(regularApplyBase.getRegularStatus(), HrEmployeeRegularStatusEnum.PENDING_REGULAR.getVal())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_CANNOT_WITHDRAW);
        }
        if (ObjectUtil.equals(regularApplyBase.getFlowStatus(), PcsFlowStateEnum.RETURNED.getCode())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_CANNOT_WITHDRAW);
        }

        // 撤回审批流
        if (ObjectUtil.equals(regularApplyBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                || ObjectUtil.equals(regularApplyBase.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode())) {
            processOperation.backEnd(id);
            processOperation.disable(id);
        } else if (ObjectUtil.equals(regularApplyBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            processOperation.cancel(id);
        }

        // 修改单据审批状态
        regularApplyBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        updateById(regularApplyBase);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> deleteRegularApply(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.PLEASE_SELECT_THE_DATA_TO_OPERATE);
        }
        List<HrEmployeeRegularApplyBase> regularApplyBases = baseMapper.selectByIds(ids);
        if (CollUtil.isEmpty(regularApplyBases)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_NOT_EXIST);
        }
        // 校验：只能是待转正和未提交的单据可以删除
        Long count = regularApplyBases.stream().filter(onboardBase ->
                !(HrEmployeeOnboardStatusEnum.PENDING_ONBOARDING.getVal().equals(onboardBase.getRegularStatus())
                        && PcsFlowStateEnum.NONE_COMMIT.getCode().equals(onboardBase.getFlowStatus()))
        ).count();
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_REGULAR_APPLY_NOT_ALLOW_DELETE);
        }
        // 删除关联附件
        sysFileService.deleteFileByObjIds(ids);
        // 删除申请单
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Page<DownListVo>> getCreatorFunnel(HrEmployeeRegularApplyPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getCreatorFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> getEmployeeFunnel(HrEmployeeRegularApplyPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getEmployeeFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> getDeptFunnel(HrEmployeeRegularApplyPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getDeptFunnel(page, reqVo));
    }

    public BaseResult<Page<DownListVo>> getPostFunnel(HrEmployeeRegularApplyPageReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getPostFunnel(page, reqVo));
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        HrEmployeeRegularApplyBase applyBase = getById(orderId);
        if (Objects.isNull(applyBase)) {
            return new HrEmployeeRegularPrintRespVo();
        }
        HrEmployeeRegularPrintRespVo printRespVo = new HrEmployeeRegularPrintRespVo();
        HrEmployeeRegularPrintRespVo.RegularBase base = new HrEmployeeRegularPrintRespVo.RegularBase();
        BeanUtils.copyProperties(applyBase, base);
        base.setEmployeeDeptName(applyBase.getDeptName());

        // 审批状态
        PcsFlowStateEnum flowStateEnum = PcsFlowStateEnum.getByCode(applyBase.getFlowStatus());
        base.setFlowStatusStr(flowStateEnum == null ? "" : flowStateEnum.getDesc());

        // 证件类型
        HrEmployeeRegularStatusEnum statusEnum = HrEmployeeRegularStatusEnum.getByVal(applyBase.getRegularStatus());
        base.setRegularStatusStr(statusEnum == null ? "" : statusEnum.getDesc());

        // 设置部门名称
        Set<SysDept> deptSet = sysUserDeptService.getDeptByUserIds(Collections.singleton(applyBase.getCreateBy()));
        if (CollUtil.isNotEmpty(deptSet)) {
            String createDeptNameStr = deptSet.stream().map(SysDept::getDeptName).collect(Collectors.joining(StrPool.COMMA));
            base.setCreateDeptName(createDeptNameStr);
        }
        printRespVo.setBase(base);

        // 设置审批信息
        List<HrEmployeeRelationApprovePrintVo> approveList = ApprovePrintUtil.buildApproveList(
                hiExecutionService,
                orderId,
                HrEmployeeRelationApprovePrintVo.class
        );
        printRespVo.setApproveList(approveList);

        return printRespVo;
    }

    @Override
    public Map<String, String> getSignatureMap(List<Long> orderIds) {
        Map<String, String> result = Maps.newHashMap();
        if (CollUtil.isEmpty(orderIds)) {
            return result;
        }
        List<HrEmployeeRegularApplyBase> billBaseList = listByIds(orderIds);
        if (CollUtil.isEmpty(billBaseList)) {
            return result;
        }
        Map<Long, Integer> flowStateMap = Maps.newHashMap();
        for (HrEmployeeRegularApplyBase billBase : billBaseList) {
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

    /**
     * 批量生效到期转正申请，并同步刷新受影响员工的考勤归属和今日/未来结果。
     *
     * @param now 当前任务时间
     */
    @Transactional(rollbackFor = Exception.class)
    public void effectRegular(Date now) {
        log.info("【自动转正定时任务】开始执行，当前执行时间：{}", now);

        // 1. 查询满足需要自动转正的单据（审批通过 并且当前时间已经达到申请转正时间）
        List<HrEmployeeRegularApplyBase> regularApplyBases = baseMapper.listNeedEffect(now);
        // 过滤出满足条件的转正申请单
        if (CollUtil.isEmpty(regularApplyBases)) {
            log.warn("【自动转正定时任务】暂无需要转正的员工，任务结束");
            return;
        }
        log.info("【自动转正定时任务】查询到待转正单据数量：{} 条", regularApplyBases.size());

        // 2. 获取提取员工ID
        List<Long> employeeIds = regularApplyBases.stream().map(HrEmployeeRegularApplyBase::getEmployeeId).toList();
        Map<String, List<HrEmployeeRegularApplyBase>> applicationsByTenantOrg = regularApplyBases.stream()
                .collect(Collectors.groupingBy(apply -> apply.getTenantId() + ":" + apply.getOrgId(),
                        LinkedHashMap::new, Collectors.toList()));
        applicationsByTenantOrg.keySet().stream().sorted().forEach(key -> {
            HrEmployeeRegularApplyBase apply = applicationsByTenantOrg.get(key).get(0);
            attendancePersonnel.lock(apply.getTenantId(), apply.getOrgId());
        });
        // 3. 获取员工对应的工作信息
        List<HrEmployeeFileJob> jobs = employeeFileJobService.getJobByEmployeeIds(employeeIds);
        if (CollUtil.isEmpty(jobs)) {
            log.warn("【自动转正定时任务】待转正员工未查询到岗位信息，员工数={}，员工ID样例={}",
                    employeeIds.size(), employeeIds.stream().limit(20).toList());
            return;
        }
        Set<Long> jobEmployeeIds = jobs.stream().filter(Objects::nonNull)
                .map(HrEmployeeFileJob::getEmployeeId).collect(Collectors.toSet());
        Set<Long> eligibleEmployeeIds = jobs.stream().filter(Objects::nonNull)
                .filter(job -> Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.PROBATION.getVal())
                        || Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.REGULAR.getVal()))
                .map(HrEmployeeFileJob::getEmployeeId).collect(Collectors.toSet());
        List<HrEmployeeRegularApplyBase> completableApplications = regularApplyBases.stream()
                .filter(apply -> eligibleEmployeeIds.contains(apply.getEmployeeId())).toList();
        List<Long> missingJobEmployeeIds = regularApplyBases.stream()
                .map(HrEmployeeRegularApplyBase::getEmployeeId)
                .filter(employeeId -> !jobEmployeeIds.contains(employeeId)).distinct().toList();
        if (!missingJobEmployeeIds.isEmpty()) {
            log.warn("【自动转正定时任务】部分员工岗位缺失，申请保持待转正，员工数={}，员工ID样例={}",
                    missingJobEmployeeIds.size(), missingJobEmployeeIds.stream().limit(20).toList());
        }
        List<Long> ineligibleEmployeeIds = regularApplyBases.stream()
                .map(HrEmployeeRegularApplyBase::getEmployeeId)
                .filter(jobEmployeeIds::contains)
                .filter(employeeId -> !eligibleEmployeeIds.contains(employeeId)).distinct().toList();
        if (!ineligibleEmployeeIds.isEmpty()) {
            log.warn("【自动转正定时任务】员工状态不允许转正，申请保持待处理，员工数={}，员工ID样例={}",
                    ineligibleEmployeeIds.size(), ineligibleEmployeeIds.stream().limit(20).toList());
        }
        if (CollUtil.isEmpty(completableApplications)) {
            log.warn("【自动转正定时任务】没有可完成的转正申请，任务结束");
            return;
        }

        // 4. 筛选出满足条件的员工（试用期）
        List<HrEmployeeFileJob> needUpdateJobs = new ArrayList<>();
        for (HrEmployeeFileJob job : jobs) {
            if (job != null && Objects.equals(job.getEmployeeStatus(), HrEmploymentStatusEnum.PROBATION.getVal())) {
                needUpdateJobs.add(job);
            }
        }
        log.info("【自动转正定时任务】查询到员工岗位信息数量：{} 条", jobs.size());

        Map<Long, Date> employeeRegularDateMap = completableApplications.stream()
                .collect(Collectors.toMap(HrEmployeeRegularApplyBase::getEmployeeId, HrEmployeeRegularApplyBase::getApplyRegularDate, (a, b) -> a));

        // 更新员工信息
        log.info("【自动转正定时任务】筛选出待转正岗位数量：{} 条", needUpdateJobs.size());

        if (CollUtil.isNotEmpty(needUpdateJobs)) {
            log.info("【自动转正定时任务】开始批量更新员工转正状态...");
            for (HrEmployeeFileJob needUpdateJob : needUpdateJobs) {
                if (employeeRegularDateMap.containsKey(needUpdateJob.getEmployeeId())) {
                    needUpdateJob.setRegularDate(employeeRegularDateMap.get(needUpdateJob.getEmployeeId()));
                }
            }
            Map<String, List<HrEmployeeFileJob>> jobsByTenantOrg = needUpdateJobs.stream()
                    .collect(Collectors.groupingBy(job -> job.getTenantId() + ":" + job.getOrgId(),
                            LinkedHashMap::new, Collectors.toList()));
            employeeFileJobService.updateEmployeeRegularBatch(needUpdateJobs);
            jobsByTenantOrg.forEach((key, orgJobs) -> attendancePersonnel.refresh(
                    orgJobs.get(0).getTenantId(), orgJobs.get(0).getOrgId(),
                    orgJobs.stream().map(HrEmployeeFileJob::getEmployeeId).toList()));
            log.info("【自动转正定时任务】员工岗位转正更新完成，更新数量：{} 条", needUpdateJobs.size());
        } else {
            log.info("【自动转正定时任务】无需要更新转正状态的员工岗位");
        }

        log.info("【自动转正定时任务】开始更新转正申请单状态...");
        // 更新转正申请单 状态
        baseMapper.updateRegularApplyBatch(completableApplications);
        log.info("【自动转正定时任务】转正申请单状态更新完成，更新数量：{} 条", completableApplications.size());
        log.info("【自动转正定时任务】全部执行完成");
    }

    public Boolean preRegularCheck(Long employeeId) {
        Long l = baseMapper.selectCount(new LambdaQueryWrapper<HrEmployeeRegularApplyBase>()
                .eq(HrEmployeeRegularApplyBase::getEmployeeId, employeeId)
                .eq(HrEmployeeRegularApplyBase::getRegularStatus, HrEmployeeRegularStatusEnum.PENDING_REGULAR.getVal())
                .ne(HrEmployeeRegularApplyBase::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode()));
        if (l > 0) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }
}
