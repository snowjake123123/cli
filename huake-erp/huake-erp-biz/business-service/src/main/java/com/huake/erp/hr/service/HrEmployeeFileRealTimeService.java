package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.entity.HrEmployeeFileBank;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileCertificate;
import com.huake.erp.hr.entity.HrEmployeeFileContract;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrEmployeeFileEducation;
import com.huake.erp.hr.entity.HrEmployeeFileEmergency;
import com.huake.erp.hr.entity.HrEmployeeFileFamily;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrEmployeeFileWorkExp;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.enums.HrEmployeeJobHistoryStatusEnum;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;
import com.huake.erp.hr.vo.req.HrEmployeeFileAttachRealTimeVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileCertificateVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileContractVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileEducationVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 员工档案各模块实时保存。
 *
 * @author jiangzc
 * @since 2026-04-09
 */
@Service
@Slf4j
public class HrEmployeeFileRealTimeService {

    @Resource
    private SysFileService sysFileService;
    @Resource
    private HrEmployeeFileService hrEmployeeFileBaseService;
    @Resource
    private HrEmployeeFileJobService hrEmployeeFileJobService;
    @Resource
    private HrEmployeeJobHistoryService jobHistoryService;
    @Resource
    private HrEmployeeFileDeptPostService hrEmployeeFileDeptPostService;
    @Resource
    private HrEmployeeFileFamilyContactService hrEmployeeFileFamilyContactService;
    @Resource
    private HrEmployeeFileEmergencyService hrEmployeeFileEmergencyService;
    @Resource
    private HrEmployeeFileEducationService hrEmployeeFileEducationService;
    @Resource
    private HrEmployeeFileWorkExpService hrEmployeeFileWorkExpService;
    @Resource
    private HrEmployeeFileCertificateService hrEmployeeFileCertificateService;
    @Resource
    private HrEmployeeFileContractService hrEmployeeFileContractService;
    @Resource
    private HrEmployeeFileBankService hrEmployeeFileBankService;
    @Resource
    private HrEmployeeFileCredentialService hrEmployeeFileCredentialService;
    @Resource
    private SysUserService sysUserService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;


    /**
     * 修改员工基本信息，账号关联变化同时协调考勤归属。
     *
     * @param partialVo 字段更新请求
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateBase(EditPartialVo partialVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        boolean attendanceChanged = partialVo.getFieldMap().containsKey("userId");
        if (attendanceChanged) {
            attendancePersonnel.lock(simpleUser.getTenantId(), simpleUser.getOrgId());
        }
        ErrorCodeModel errorCodeModel = hrEmployeeFileBaseService.baseCheck(partialVo);
        if (errorCodeModel != null) {
            return BaseResult.ofFail(errorCodeModel);
        }

        UpdateWrapper<HrEmployeeFileBase> hrEmployeeFileBaseUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(
                HrEmployeeFileBase.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileBaseService.update(hrEmployeeFileBaseUpdateWrapper);
        triggerSyncToUser(partialVo.getId(), partialVo.getFieldMap());
        if (attendanceChanged) {
            attendancePersonnel.refresh(simpleUser.getTenantId(), simpleUser.getOrgId(), List.of(partialVo.getId()));
        }
        return BaseResult.ofSuccess();
    }

    // ===================== 2. 工作信息 =====================

    /**
     * 保存工作信息，同事务同步入职日期、离职日期和任职状态。
     *
     * @param employeeId 员工档案ID
     * @param partialVo 字段更新请求
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateJob(Long employeeId, EditPartialVo partialVo) {
        Map<String, Object> fieldMap = partialVo.getFieldMap();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        boolean attendanceChanged = fieldMap.containsKey("entryDate") || fieldMap.containsKey("employeeStatus")
                || fieldMap.containsKey("leaveDate");
        if (attendanceChanged) {
            attendancePersonnel.lock(simpleUser.getTenantId(), simpleUser.getOrgId());
        }
        HrEmployeeFileJob oldJob = getEmployeeRecord(hrEmployeeFileJobService, employeeId, partialVo, true);
        boolean insert = oldJob == null;
        if (insert) {
            // 首次填写以空工作信息作为变更前状态，继续执行下方日期校验。
            oldJob = new HrEmployeeFileJob();
        }
        fieldMap = partialVo.getFieldMap();
        boolean statusChanged = fieldMap.containsKey("employeeStatus");
        Integer targetStatus = resolveTargetStatus(oldJob, fieldMap);
        // 手动改为已退休：离职日期填充为修改当日（档案与履历同步）
        if (statusChanged && HrEmploymentStatusEnum.RETIRED.getVal().equals(targetStatus)) {
            fieldMap.put("leaveDate", new Date());
        }
        // 手动改为在职类状态（复职）：清空档案离职日期（履历同步清空）
        if (statusChanged && isActiveStatus(targetStatus)) {
            fieldMap.put("leaveDate", null);
        }
        // 已离职状态离职日期必填（状态改为已离职、或已离职状态下修改离职日期）
        if (HrEmploymentStatusEnum.RESIGNED.getVal().equals(targetStatus)
                && (statusChanged || fieldMap.containsKey("leaveDate"))) {
            Object leaveDateVal = fieldMap.containsKey("leaveDate") ? fieldMap.get("leaveDate") : oldJob.getLeaveDate();
            if (leaveDateVal == null || CharSequenceUtil.isBlank(leaveDateVal.toString())) {
                throw new ServiceException(HrErrorCode.HR_EMPLOYEE_LEAVE_DATE_REQUIRED);
            }
        }
        // 未变更状态且属于在职类（页面隐藏离职日期）：防御异常调用，离职日期不落库；状态变更的清空意图不受影响
        if (!statusChanged && isActiveStatus(targetStatus)) {
            fieldMap.remove("leaveDate");
        }

        UpdateWrapper<HrEmployeeFileJob> jobUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(
                HrEmployeeFileJob.class, partialVo.getId(), fieldMap);
        if (CharSequenceUtil.isBlank(jobUpdateWrapper.getSqlSet())) {
            return BaseResult.ofSuccess();
        }
        Long jobId = partialVo.getId();
        if (insert) {
            HrEmployeeFileJob newJob = createEmployeeRecord(HrEmployeeFileJob.class, employeeId, partialVo);
            if (!hrEmployeeFileJobService.save(newJob)) {
                throw new ServiceException(CommonErrorCode.EDIT_FAIL);
            }
            jobId = newJob.getId();
        } else {
            hrEmployeeFileJobService.update(jobUpdateWrapper);
        }
        // 获取更新后的工作信息
        HrEmployeeFileJob job = hrEmployeeFileJobService.getById(jobId);
        if (ObjectUtil.isNotNull(job)) {
            syncJobHistory(job, fieldMap);
            triggerSyncToUser(job.getEmployeeId(), fieldMap);
            boolean statusActuallyChanged = !Objects.equals(oldJob.getEmployeeStatus(), job.getEmployeeStatus());
            if (statusActuallyChanged && job.getEmployeeStatus() != null) {
                hrEmployeeFileJobService.publishStatusChanges(List.of(job.getEmployeeId()));
            }
            if (attendanceChanged && (statusActuallyChanged || !Objects.equals(oldJob.getEntryDate(), job.getEntryDate())
                    || !Objects.equals(oldJob.getLeaveDate(), job.getLeaveDate()))) {
                attendancePersonnel.refresh(simpleUser.getTenantId(), simpleUser.getOrgId(), List.of(job.getEmployeeId()), true);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 目标员工状态：本次提交未含员工状态则取档案当前值；
     * 显式提交 null/空串（如清空离职日期时一并清空状态）则视为目标状态未设置，不再按档案当前状态拦截
     */
    private Integer resolveTargetStatus(HrEmployeeFileJob oldJob, Map<String, Object> fieldMap) {
        if (!fieldMap.containsKey("employeeStatus")) {
            return oldJob.getEmployeeStatus();
        }
        Object statusVal = fieldMap.get("employeeStatus");
        if (statusVal == null || CharSequenceUtil.isBlank(String.valueOf(statusVal))) {
            return null;
        }
        if (statusVal instanceof Integer) {
            return (Integer) statusVal;
        }
        return Integer.valueOf(String.valueOf(statusVal));
    }

    /**
     * 是否在职类状态：试用期、已转正、待岗/停工
     */
    private boolean isActiveStatus(Integer employeeStatus) {
        return HrEmploymentStatusEnum.PROBATION.getVal().equals(employeeStatus)
                || HrEmploymentStatusEnum.REGULAR.getVal().equals(employeeStatus)
                || HrEmploymentStatusEnum.WAITING_POST.getVal().equals(employeeStatus);
    }

    /**
     * 工作信息变更同步任职履历（最近一条）：
     * 修改入职日期 → 同步履历入职日期；
     * 修改离职日期（已离职/已退休状态）→ 同步履历离职日期；
     * 修改员工状态 → 按状态映射同步履历状态与离职日期（复职清空离职日期）
     */
    private void syncJobHistory(HrEmployeeFileJob job, Map<String, Object> fieldMap) {
        boolean entryChanged = fieldMap.containsKey("entryDate");
        boolean statusChanged = fieldMap.containsKey("employeeStatus");
        boolean leaveDateChanged = fieldMap.containsKey("leaveDate");
        if (!entryChanged && !statusChanged && !leaveDateChanged) {
            return;
        }
        HrEmployeeJobHistory latestHistory = jobHistoryService.getLatestHistory(job.getEmployeeId());
        if (latestHistory == null) {
            if (HrEmploymentStatusEnum.RESIGNED.getVal().equals(job.getEmployeeStatus())) {
                hrEmployeeFileJobService.updateEmployeeStatusHistory(job.getEmployeeId(), job.getEmployeeStatus(), job.getLeaveDate());
            } else if (statusChanged && HrEmploymentStatusEnum.RETIRED.getVal().equals(job.getEmployeeStatus())) {
                // 首次录入退休状态时直接创建退休履历，保留档案上的离职日期。
                HrEmployeeJobHistory history = new HrEmployeeJobHistory();
                history.setEmployeeId(job.getEmployeeId());
                history.setEntryDate(job.getEntryDate() == null ? job.getLeaveDate() : job.getEntryDate());
                history.setLeaveDate(job.getLeaveDate());
                history.setStatus(HrEmployeeJobHistoryStatusEnum.RETIRED.getVal());
                history.setOrgId(job.getOrgId());
                history.setTenantId(job.getTenantId());
                jobHistoryService.save(history);
            } else if (entryChanged) {
                jobHistoryService.addEmployeeJobHistory(job);
            }
            return;
        }
        if (entryChanged) {
            latestHistory.setEntryDate(job.getEntryDate());
        }
        if (statusChanged) {
            Integer employeeStatus = job.getEmployeeStatus();
            if (HrEmploymentStatusEnum.RESIGNED.getVal().equals(employeeStatus)) {
                latestHistory.setStatus(HrEmployeeJobHistoryStatusEnum.RESIGNED.getVal());
                latestHistory.setLeaveDate(job.getLeaveDate());
            } else if (HrEmploymentStatusEnum.RETIRED.getVal().equals(employeeStatus)) {
                latestHistory.setStatus(HrEmployeeJobHistoryStatusEnum.RETIRED.getVal());
                latestHistory.setLeaveDate(job.getLeaveDate());
            } else {
                latestHistory.setStatus(HrEmployeeJobHistoryStatusEnum.ON_JOB.getVal());
                latestHistory.setLeaveDate(null);
            }
        } else if (leaveDateChanged) {
            latestHistory.setLeaveDate(job.getLeaveDate());
        }
        // 复职必须显式写入 NULL，避免实体更新策略忽略空离职日期。
        jobHistoryService.update(new LambdaUpdateWrapper<HrEmployeeJobHistory>()
                .eq(HrEmployeeJobHistory::getId, latestHistory.getId())
                .set(entryChanged, HrEmployeeJobHistory::getEntryDate, latestHistory.getEntryDate())
                .set(statusChanged, HrEmployeeJobHistory::getStatus, latestHistory.getStatus())
                .set(statusChanged || leaveDateChanged, HrEmployeeJobHistory::getLeaveDate, latestHistory.getLeaveDate()));
    }

    /**
     * 保存部门岗位，主部门变化时同步协调考勤归属。
     *
     * @param employeeId 员工档案ID
     * @param partialVo 字段更新请求
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateDeptPost(Long employeeId, EditPartialVo partialVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        boolean attendanceChanged = partialVo.getFieldMap().containsKey("deptId")
                || partialVo.getFieldMap().containsKey("isMain");
        if (attendanceChanged) {
            attendancePersonnel.lock(simpleUser.getTenantId(), simpleUser.getOrgId());
        }
        HrEmployeeFileDeptPost before = getEmployeeRecord(hrEmployeeFileDeptPostService, employeeId, partialVo, false);
        if (before == null) {
            // 复用原新增入口的主管校验、主部门和考勤归属处理。
            HrEmployeeFileDeptPost deptPost = createEmployeeRecord(HrEmployeeFileDeptPost.class, employeeId, partialVo);
            BaseResult<Long> result = addDeptPost(deptPost);
            return result.isSuccess() ? BaseResult.ofSuccess() : BaseResult.ofFail(result.errorCode());
        }
        if (partialVo.getFieldMap().containsKey("directManagerId") || partialVo.getFieldMap().containsKey("subManagerId")) {
            List<Long> mySubordinateIds = hrEmployeeFileBaseService.checkEmployeeIsMySubordinate(employeeId, simpleUser.getOrgId());

            if (partialVo.getFieldMap().containsKey("directManagerId")) {
                Object val = partialVo.getFieldMap().get("directManagerId");
                Long newDirectManagerId = val == null ? null : Long.parseLong(val.toString());

                // 规则1：不能设置自己为自己主管
                if (Objects.equals(newDirectManagerId, employeeId)) {
                    return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_YOUR_OWN_SUPERIOR);
                }
                // 规则2：不能设置 自己的下级 为 自己的主管
                if (CollUtil.isNotEmpty(mySubordinateIds) && mySubordinateIds.contains(newDirectManagerId)) {
                    return BaseResult.ofFail(UserErrorCode.USER_NOT_SUBORDINATES_YOUR_SUPERIORS);
                }
            }

            // ================== 校验 分属主管 ==================
            if (partialVo.getFieldMap().containsKey("subManagerId")) {
                Object val = partialVo.getFieldMap().get("subManagerId");
                Long newSubManagerId = val == null ? null : Long.parseLong(val.toString());

                // 规则1：不能设置自己为自己主管
                if (Objects.equals(newSubManagerId, employeeId)) {
                    return BaseResult.ofFail(UserErrorCode.USER_NOT_YOUR_OWN_SUPERIOR);
                }
                // 规则2：不能设置 自己的下级 为 自己的主管
                if (CollUtil.isNotEmpty(mySubordinateIds) && mySubordinateIds.contains(newSubManagerId)) {
                    return BaseResult.ofFail(UserErrorCode.USER_NOT_SUBORDINATES_YOUR_SUPERIORS);
                }
            }
        }
        if (partialVo.getFieldMap().containsKey("isMain")) {
            hrEmployeeFileDeptPostService.update(new LambdaUpdateWrapper<>(HrEmployeeFileDeptPost.class)
                    .eq(HrEmployeeFileDeptPost::getEmployeeId, employeeId)
                    .set(HrEmployeeFileDeptPost::getIsMain, Boolean.FALSE));
        }

        UpdateWrapper<HrEmployeeFileDeptPost> jobUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(
                HrEmployeeFileDeptPost.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileDeptPostService.update(jobUpdateWrapper);
        if (attendanceChanged && (Boolean.TRUE.equals(before.getIsMain()) || partialVo.getFieldMap().containsKey("isMain"))) {
            attendancePersonnel.refresh(simpleUser.getTenantId(), simpleUser.getOrgId(), List.of(before.getEmployeeId()));
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 新增部门岗位，新增主部门时维护对应考勤归属。
     *
     * @param deptPost 部门岗位
     * @return 新增记录ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> addDeptPost(HrEmployeeFileDeptPost deptPost) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (Boolean.TRUE.equals(deptPost.getIsMain())) {
            attendancePersonnel.lock(simpleUser.getTenantId(), simpleUser.getOrgId());
        }
        // 判断当前所选直属主管和分属主管是否是自己的下级
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<Long> subordinates = hrEmployeeFileBaseService.checkEmployeeIsMySubordinate(deptPost.getEmployeeId(), orgId);
        if (Objects.equals(deptPost.getEmployeeId(), deptPost.getDirectManagerId())
                || Objects.equals(deptPost.getEmployeeId(), deptPost.getSubManagerId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_YOUR_OWN_SUPERIOR);
        }
        if (ObjectUtil.isNotNull(deptPost.getDirectManagerId()) && subordinates.contains(deptPost.getDirectManagerId())) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_SUBORDINATES_YOUR_SUPERIORS);
        }
        if (ObjectUtil.isNotNull(deptPost.getSubManagerId()) && subordinates.contains(deptPost.getSubManagerId())) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_SUBORDINATES_YOUR_SUPERIORS);
        }

        long deptPostId = IdWorker.getId();
        deptPost.setId(deptPostId);
        deptPost.setOrgId(orgId);
        if (Boolean.TRUE.equals(deptPost.getIsMain())) {
            hrEmployeeFileDeptPostService.update(new LambdaUpdateWrapper<HrEmployeeFileDeptPost>()
                    .eq(HrEmployeeFileDeptPost::getEmployeeId, deptPost.getEmployeeId())
                    .set(HrEmployeeFileDeptPost::getIsMain, false));
        }
        hrEmployeeFileDeptPostService.save(deptPost);
        if (Boolean.TRUE.equals(deptPost.getIsMain())) {
            attendancePersonnel.refresh(simpleUser.getTenantId(), simpleUser.getOrgId(), List.of(deptPost.getEmployeeId()));
        }
        return BaseResult.ofSuccess(deptPostId);
    }

    /**
     * 批量删除部门岗位，按受影响员工集合统一更新考勤归属。
     *
     * @param ids 部门岗位记录ID
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> deleteDeptPost(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return BaseResult.ofSuccess();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        attendancePersonnel.lock(simpleUser.getTenantId(), simpleUser.getOrgId());
        List<Long> employeeIds = hrEmployeeFileDeptPostService.listByIds(ids).stream()
                .filter(row -> Objects.equals(row.getOrgId(), simpleUser.getOrgId()) && Boolean.TRUE.equals(row.getIsMain()))
                .map(HrEmployeeFileDeptPost::getEmployeeId).distinct().toList();
        hrEmployeeFileDeptPostService.removeByIds(ids);
        attendancePersonnel.refresh(simpleUser.getTenantId(), simpleUser.getOrgId(), employeeIds);
        return BaseResult.ofSuccess();
    }

// ===================== 3. 家庭信息 =====================

    /**
     * 保存家庭信息，记录不存在时新增。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateFamily(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileFamily current = getEmployeeRecord(hrEmployeeFileFamilyContactService, employeeId, partialVo, false);
        if (current == null) {
            HrEmployeeFileFamily family = createEmployeeRecord(HrEmployeeFileFamily.class, employeeId, partialVo);
            addFamily(family);
            return BaseResult.ofSuccess(true);
        }
        UpdateWrapper<HrEmployeeFileFamily> familyUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileFamily.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileFamilyContactService.update(familyUpdateWrapper);
        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Long> addFamily(HrEmployeeFileFamily family) {
        long familyId = IdWorker.getId();
        family.setId(familyId);
        family.setOrgId(SecurityUtil.getUser().getOrgId());
        hrEmployeeFileFamilyContactService.save(family);
        return BaseResult.ofSuccess(familyId);
    }

    public BaseResult<Void> deleteFamily(List<Long> ids) {
        hrEmployeeFileFamilyContactService.removeByIds(ids);
        return BaseResult.ofSuccess();
    }

// ===================== 4. 紧急联系人 =====================

    public BaseResult<Boolean> updateEmergency(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileEmergency existing = null;
        if (JHLongUtil.isNotNullOrZero(partialVo.getId())) {
            existing = hrEmployeeFileEmergencyService.getById(partialVo.getId());
        }
        if (existing == null) {
            // 兼容无紧急联系人记录的员工（detail 查询会 new 空对象返回，无 id）：
            // 约定 fieldMap 携带 employeeId，按员工兜底查询，查到则改，查不到则新增
            existing = hrEmployeeFileEmergencyService.getEmergencyContactByEmployeeId(employeeId);
            if (existing == null) {
                HrEmployeeFileEmergency emergency = new HrEmployeeFileEmergency();
                BeanUtil.fillBeanWithMap(partialVo.getFieldMap(), emergency, true);
                emergency.setId(IdWorker.getId());
                emergency.setEmployeeId(employeeId);
                emergency.setOrgId(SecurityUtil.getUser().getOrgId());
                hrEmployeeFileEmergencyService.save(emergency);
                return BaseResult.ofSuccess();
            }
        }
        UpdateWrapper<HrEmployeeFileEmergency> emergencyUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileEmergency.class, existing.getId(), partialVo.getFieldMap());
        hrEmployeeFileEmergencyService.update(emergencyUpdateWrapper);
        return BaseResult.ofSuccess();
    }

// ===================== 5. 教育背景 =====================

    /**
     * 保存教育背景，新增和更新均保留重复校验。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateEducation(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileEducation current = getEmployeeRecord(hrEmployeeFileEducationService, employeeId, partialVo, false);
        if (current == null) {
            HrEmployeeFileEducationVo education = createEmployeeRecord(HrEmployeeFileEducationVo.class, employeeId, partialVo);
            BaseResult<Long> result = addEducation(education);
            return result.isSuccess() ? BaseResult.ofSuccess() : BaseResult.ofFail(result.errorCode());
        }
        BeanUtil.fillBeanWithMap(partialVo.getFieldMap(), current, true);
        if (hrEmployeeFileEducationService.existsDuplicate(current, partialVo.getId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_EDUCATION_DUPLICATE);
        }
        UpdateWrapper<HrEmployeeFileEducation> educationUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileEducation.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileEducationService.update(educationUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Long> addEducation(HrEmployeeFileEducationVo education) {
        if (hrEmployeeFileEducationService.existsDuplicate(education, null)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_EDUCATION_DUPLICATE);
        }
        long educationId = IdWorker.getId();
        education.setId(educationId);
        education.setOrgId(SecurityUtil.getUser().getOrgId());
        hrEmployeeFileEducationService.save(education);

        // 附件处理
        if (CollUtil.isNotEmpty(education.getDiplomaFileReq()) || CollUtil.isNotEmpty(education.getAcademicCertificateFileReq())) {
            // 所有关联附件
            List<BizFileReq> attachmentList = new ArrayList<>();
            // 学位证书
            List<BizFileReq> diplomaFileReq = education.getDiplomaFileReq();
            if (CollUtil.isNotEmpty(diplomaFileReq)) {
                for (BizFileReq bizFileReq : diplomaFileReq) {
                    bizFileReq.setObjId(educationId);
                    bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_EDUCATION_DIPLOMA.getObjType());
                    attachmentList.add(bizFileReq);
                }
            }

            // 学历证书
            List<BizFileReq> academicCertificateFileReq = education.getAcademicCertificateFileReq();
            if (CollUtil.isNotEmpty(academicCertificateFileReq)) {
                for (BizFileReq bizFileReq : academicCertificateFileReq) {
                    bizFileReq.setObjId(educationId);
                    bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_EDUCATION_ACADEMIC_CERTIFICATE.getObjType());
                    attachmentList.add(bizFileReq);
                }
            }
            // 插入所有关联附件
            sysFileService.updateFileRelated(attachmentList, null);
        }
        return BaseResult.ofSuccess(educationId);
    }

    public BaseResult<Void> deleteEducation(List<Long> ids) {
        hrEmployeeFileEducationService.removeByIds(ids);
        return BaseResult.ofSuccess();
    }

// ===================== 6. 工作经历 =====================

    /**
     * 保存工作经历，新增和更新均保留重复校验。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateWorkExp(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileWorkExp current = getEmployeeRecord(hrEmployeeFileWorkExpService, employeeId, partialVo, false);
        if (current == null) {
            HrEmployeeFileWorkExp workExp = createEmployeeRecord(HrEmployeeFileWorkExp.class, employeeId, partialVo);
            BaseResult<Long> result = addWorkExp(workExp);
            return result.isSuccess() ? BaseResult.ofSuccess() : BaseResult.ofFail(result.errorCode());
        }
        BeanUtil.fillBeanWithMap(partialVo.getFieldMap(), current, true);
        if (hrEmployeeFileWorkExpService.existsDuplicate(current, partialVo.getId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_WORK_EXP_DUPLICATE);
        }
        UpdateWrapper<HrEmployeeFileWorkExp> workExpUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileWorkExp.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileWorkExpService.update(workExpUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Long> addWorkExp(HrEmployeeFileWorkExp workExp) {
        if (hrEmployeeFileWorkExpService.existsDuplicate(workExp, null)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_WORK_EXP_DUPLICATE);
        }
        long workExpId = IdWorker.getId();
        workExp.setId(workExpId);
        workExp.setOrgId(SecurityUtil.getUser().getOrgId());
        hrEmployeeFileWorkExpService.save(workExp);
        return BaseResult.ofSuccess(workExpId);
    }

    public BaseResult<Void> deleteWorkExp(List<Long> ids) {
        hrEmployeeFileWorkExpService.removeByIds(ids);
        return BaseResult.ofSuccess();
    }

// ===================== 7. 资格证书 =====================

    /**
     * 保存资格证书，记录不存在时复用新增及附件关联逻辑。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateCertificate(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileCertificate current = getEmployeeRecord(hrEmployeeFileCertificateService, employeeId, partialVo, false);
        if (current == null) {
            HrEmployeeFileCertificateVo certificate = createEmployeeRecord(HrEmployeeFileCertificateVo.class, employeeId, partialVo);
            BaseResult<Long> result = addCertificate(certificate);
            return result.isSuccess() ? BaseResult.ofSuccess() : BaseResult.ofFail(result.errorCode());
        }
        UpdateWrapper<HrEmployeeFileCertificate> certificateUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileCertificate.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileCertificateService.update(certificateUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Long> addCertificate(HrEmployeeFileCertificateVo certificate) {
        long certificateId = IdWorker.getId();
        certificate.setId(certificateId);
        certificate.setOrgId(SecurityUtil.getUser().getOrgId());
        hrEmployeeFileCertificateService.save(certificate);

        if (CollUtil.isNotEmpty(certificate.getCertificateFileReq())) {
            List<BizFileReq> attachmentList = new ArrayList<>();
            List<BizFileReq> certificateFileReq = certificate.getCertificateFileReq();
            for (BizFileReq bizFileReq : certificateFileReq) {
                bizFileReq.setObjId(certificate.getId());
                bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_CERTIFICATE.getObjType());
                attachmentList.add(bizFileReq);
            }
            sysFileService.updateFileRelated(attachmentList, null);
        }
        return BaseResult.ofSuccess(certificateId);
    }

    public BaseResult<Void> deleteCertificate(List<Long> ids) {
        hrEmployeeFileCertificateService.removeByIds(ids);
        return BaseResult.ofSuccess();
    }


// ===================== 8. 合同信息 =====================

    /**
     * 保存合同信息，新增时沿用重复校验和附件关联逻辑。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateContract(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileContract current = getEmployeeRecord(hrEmployeeFileContractService, employeeId, partialVo, false);
        if (current == null) {
            HrEmployeeFileContractVo contract = createEmployeeRecord(HrEmployeeFileContractVo.class, employeeId, partialVo);
            BaseResult<Long> result = addContract(contract);
            return result.isSuccess() ? BaseResult.ofSuccess() : BaseResult.ofFail(result.errorCode());
        }
        BeanUtil.fillBeanWithMap(partialVo.getFieldMap(), current, true);
        if (hrEmployeeFileContractService.existsDuplicate(current, partialVo.getId())) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_CONTRACT_DUPLICATE);
        }
        UpdateWrapper<HrEmployeeFileContract> contractUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileContract.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileContractService.update(contractUpdateWrapper);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Long> addContract(HrEmployeeFileContractVo contract) {
        if (hrEmployeeFileContractService.existsDuplicate(contract, null)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_CONTRACT_DUPLICATE);
        }
        long contractId = IdWorker.getId();
        contract.setId(contractId);
        contract.setOrgId(SecurityUtil.getUser().getOrgId());
        hrEmployeeFileContractService.save(contract);

        if (CollUtil.isNotEmpty(contract.getContractFileReq())) {
            List<BizFileReq> attachmentList = new ArrayList<>();
            List<BizFileReq> contractFileReq = contract.getContractFileReq();
            for (BizFileReq bizFileReq : contractFileReq) {
                bizFileReq.setObjId(contract.getId());
                bizFileReq.setObjType(FileObjTypeEnum.EMPLOYEE_CONTRACT.getObjType());
                attachmentList.add(bizFileReq);
            }
            sysFileService.updateFileRelated(attachmentList, null);
        }
        return BaseResult.ofSuccess(contractId);
    }

    public BaseResult<Void> deleteContract(List<Long> ids) {
        hrEmployeeFileContractService.removeByIds(ids);
        return BaseResult.ofSuccess();
    }

// ===================== 9. 银行账户 =====================

    /**
     * 保存银行账户，按员工兜底查询，缺失时新增。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateBank(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileBank current = getEmployeeRecord(hrEmployeeFileBankService, employeeId, partialVo, true);
        if (current == null) {
            HrEmployeeFileBank bank = createEmployeeRecord(HrEmployeeFileBank.class, employeeId, partialVo);
            if (!hrEmployeeFileBankService.save(bank)) {
                throw new ServiceException(CommonErrorCode.EDIT_FAIL);
            }
            return BaseResult.ofSuccess();
        }
        UpdateWrapper<HrEmployeeFileBank> bankUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(HrEmployeeFileBank.class, partialVo.getId(), partialVo.getFieldMap());
        hrEmployeeFileBankService.update(bankUpdateWrapper);
        return BaseResult.ofSuccess();
    }

// ===================== 10. 证件信息 =====================

    /**
     * 保存证件信息，首次填写和后续修改均同步关联账号。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateCredential(Long employeeId, EditPartialVo partialVo) {
        HrEmployeeFileCredential credential = getEmployeeRecord(hrEmployeeFileCredentialService, employeeId, partialVo, true);
        if (credential == null) {
            credential = createEmployeeRecord(HrEmployeeFileCredential.class, employeeId, partialVo);
            if (!hrEmployeeFileCredentialService.save(credential)) {
                throw new ServiceException(CommonErrorCode.EDIT_FAIL);
            }
        } else {
            ErrorCodeModel check = hrEmployeeFileCredentialService.check(partialVo);
            if (check != null) {
                return BaseResult.ofFail(check);
            }
            UpdateWrapper<HrEmployeeFileCredential> credentialUpdateWrapper = EntityPartialUpdateUtil.buildUpdateWrapper(
                    HrEmployeeFileCredential.class, partialVo.getId(), partialVo.getFieldMap());
            hrEmployeeFileCredentialService.update(credentialUpdateWrapper);
        }
        triggerSyncToUser(employeeId, partialVo.getFieldMap());
        return BaseResult.ofSuccess();
    }

    /**
     * 校验档案及子记录归属，单记录模块无有效主键时按员工查询。
     */
    private <T> T getEmployeeRecord(IService<T> service, Long employeeId, EditPartialVo partialVo, boolean singleRecord) {
        if (!JHLongUtil.isNotNullOrZero(employeeId)) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_NOT_SELECTED);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrEmployeeFileBase employee = hrEmployeeFileBaseService.getById(employeeId);
        if (employee == null || !Objects.equals(employee.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }
        // 归属字段及主键由服务端控制。
        Map<String, Object> fieldMap = new HashMap<>(partialVo.getFieldMap());
        fieldMap.keySet().removeAll(Set.of("id", "employeeId", "orgId", "tenantId"));
        if (fieldMap.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_UPDATE_PARAM_ERROR);
        }
        partialVo.setFieldMap(fieldMap);
        Long recordId = partialVo.getId();
        // 详情占位ID等于员工ID，直接按员工查找真实记录。
        boolean placeholderId = singleRecord && Objects.equals(recordId, employeeId);
        T record = JHLongUtil.isNotNullOrZero(recordId) && !placeholderId ? service.getById(recordId) : null;
        if (record != null && (!Objects.equals(employeeId, BeanUtil.getProperty(record, "employeeId"))
                || !Objects.equals(simpleUser.getOrgId(), BeanUtil.getProperty(record, "orgId")))) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_UPDATE_PARAM_ERROR);
        }
        if (record == null && singleRecord) {
            record = service.getOne(new QueryWrapper<T>().eq("employee_id", employeeId).eq("org_id", simpleUser.getOrgId()));
        }
        if (record != null) {
            partialVo.setId(BeanUtil.getProperty(record, "id"));
        }
        return record;
    }

    /**
     * 将首次填写的字段转换为待保存记录，补齐员工和组织归属。
     */
    private <T> T createEmployeeRecord(Class<T> entityClass, Long employeeId, EditPartialVo partialVo) {
        T record = BeanUtil.toBean(partialVo.getFieldMap(), entityClass);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BeanUtil.setProperty(record, "employeeId", employeeId);
        BeanUtil.setProperty(record, "orgId", simpleUser.getOrgId());
        return record;
    }

    public BaseResult<List<BizFileResp>> updatePersonalData(HrEmployeeFileAttachRealTimeVo attrVo) {
        sysFileService.updateFileRelated(attrVo.getFileAttachment(), attrVo.getObjId());
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjIdAndObjType(attrVo.getObjId(), attrVo.getObjType());
        return BaseResult.ofSuccess(files);
    }

    /**
     * 在人事档案修改时，反向汇聚跨表信息至 DTO 并推送给用户系统更新
     */
    private void triggerSyncToUser(Long employeeId, Map<String, Object> fieldMap) {
        // 相关字段变更才触发同步
        if (CollUtil.isEmpty(fieldMap)) {
            return;
        }
        Set<String> changedFields = new HashSet<>();
        for (String fieldName : fieldMap.keySet()) {
            if ("employeeName".equals(fieldName) || "englishName".equals(fieldName)
                    || "employeeJobNumber".equals(fieldName) || "entryDate".equals(fieldName)
                    || "gender".equals(fieldName) || "idNo".equals(fieldName)
                    || "workEmail".equals(fieldName) || "workPhone".equals(fieldName)) {
                changedFields.add(fieldName);
            }
        }
        if (CollUtil.isEmpty(changedFields)) {
            return;
        }

        HrEmployeeFileBase base = hrEmployeeFileBaseService.getById(employeeId);
        if (base == null || base.getUserId() == null) {
            return;
        }
        HrEmployeeFileJob job = hrEmployeeFileJobService.getOne(new LambdaQueryWrapper<HrEmployeeFileJob>()
                .eq(HrEmployeeFileJob::getEmployeeId, employeeId)
                .last("LIMIT 1"));

        // 由于 Credential 表设计为 employeeId 为外键，查询主身份证
        HrEmployeeFileCredential credential = hrEmployeeFileCredentialService.getOne(
                new LambdaQueryWrapper<HrEmployeeFileCredential>()
                        .eq(HrEmployeeFileCredential::getEmployeeId, employeeId));

        UserEmployeeSyncDTO dto = new UserEmployeeSyncDTO();
        dto.setUserId(base.getUserId());
        dto.setRealName(base.getEmployeeName());
        dto.setEnglishName(base.getEnglishName());
        dto.setUserNo(base.getEmployeeJobNumber());
        dto.setGender(base.getGender());
        dto.setChangedFields(changedFields);
        dto.setSyncSource("HR_TO_USER");

        if (job != null) {
            dto.setHireDate(job.getEntryDate());
            dto.setWorkPhone(job.getWorkPhone());
            dto.setWorkEmail(job.getWorkEmail());
        }
        if (Objects.nonNull(credential)) {
            dto.setIdNo(credential.getIdNo());
        }
        sysUserService.syncUserAndAccountFromEmployee(dto);
    }
}
