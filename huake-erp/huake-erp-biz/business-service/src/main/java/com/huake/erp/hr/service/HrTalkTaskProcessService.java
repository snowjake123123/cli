package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.HrEmployeeFileDeptPostMapper;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.enums.HrTalkRelationTypeEnum;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrTalkAttendee;
import com.huake.erp.hr.entity.HrTalkRelation;
import com.huake.erp.hr.entity.HrTalkSignRecord;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.enums.HrTalkOperateTypeEnum;
import com.huake.erp.hr.enums.HrTalkSceneEnum;
import com.huake.erp.hr.enums.HrTalkSignActionEnum;
import com.huake.erp.hr.enums.HrTalkSignRoleEnum;
import com.huake.erp.hr.enums.HrTalkStatusEnum;
import com.huake.erp.hr.dao.HrTalkAttendeeMapper;
import com.huake.erp.hr.dao.HrTalkRelationMapper;
import com.huake.erp.hr.dao.HrTalkSignRecordMapper;
import com.huake.erp.hr.dao.HrTalkTaskMapper;
import com.huake.erp.hr.vo.req.HrTalkActionReqVo;
import com.huake.erp.hr.vo.req.HrTalkCancelReqVo;
import com.huake.erp.hr.vo.req.HrTalkDuplicateCheckReqVo;
import com.huake.erp.hr.vo.req.HrTalkRelationActionReqVo;
import com.huake.erp.hr.vo.req.HrTalkSignReqVo;
import com.huake.erp.hr.vo.req.HrTalkTaskUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrTalkAttendeeVo;
import com.huake.erp.hr.vo.resp.HrTalkRelationRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTaskDetailRespVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 面谈任务流程 服务实现类（新增/编辑/物理删除/状态流转（含实际起止时间）/签字确认（含签章快照）+ 操作记录留痕）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkTaskProcessService extends ServiceImpl<HrTalkTaskMapper, HrTalkTask> {

    /**
     * 需要签字确认：是
     */
    private static final Integer NEED_SIGN_YES = 1;

    /**
     * 操作详情时间格式（字段级 diff 展示）
     */
    private static final String DIFF_TIME_PATTERN = "yyyy-MM-dd HH:mm";

    @Resource
    private HrTalkTaskMapper hrTalkTaskMapper;

    @Resource
    private HrTalkTaskService hrTalkTaskService;

    @Resource
    private HrTalkTaskPermissionQueryService permissionQueryService;

    @Resource
    private HrTalkOperateRecordService hrTalkOperateRecordService;

    @Resource
    private HrTalkCommentService hrTalkCommentService;

    @Resource
    private HrTalkAttendeeMapper hrTalkAttendeeMapper;

    @Resource
    private HrTalkRelationMapper hrTalkRelationMapper;

    @Resource
    private HrTalkSignRecordMapper hrTalkSignRecordMapper;

    @Resource
    private HrEmployeeFileMapper hrEmployeeFileMapper;

    @Resource
    private HrEmployeePermissionService hrEmployeePermissionService;

    @Resource
    private HrEmployeeFileDeptPostMapper employeeFileDeptPostMapper;

    @Resource
    private SysDeptMapper sysDeptMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private HrTalkRelationLoadService hrTalkRelationLoadService;

    @Resource
    private HrTalkRelationQueryService hrTalkRelationQueryService;

    /**
     * 新增面谈任务（编号生成 + 冗余换算 + 所属部门校验 + 子表写入 + 附件关联 + 操作记录）
     *
     * @param reqVo 任务信息
     * @return 任务详情
     */
    @Transactional(rollbackFor = Exception.class)
    public HrTalkTaskDetailRespVo insert(HrTalkTaskUpsertVo reqVo) {
        checkButtonPermission("hr:talk:task:add", CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        // 1. 校验被面谈人档案、主谈人约束与所属部门（限被面谈人所属任一部门，B12）
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrEmployeeFileBase employee = validateInterviewee(reqVo);
        validateUpsert(reqVo, employee.getUserId(), false);
        // 1.5 防重兜底（R-03 纵深防御）：预检确认后带 duplicateConfirmed 放行；未确认命中未完成任务即拦截
        if (!Boolean.TRUE.equals(reqVo.getDuplicateConfirmed())) {
            HrTalkDuplicateCheckReqVo checkVo = new HrTalkDuplicateCheckReqVo();
            checkVo.setIntervieweeId(reqVo.getIntervieweeId());
            checkVo.setScene(reqVo.getScene());
            List<String> duplicateCodes = hrTalkTaskService.duplicateCheck(checkVo);
            if (CollUtil.isNotEmpty(duplicateCodes)) {
                // args[0]=被面谈人姓名（提醒文案展示），args[1]=未完成任务编号串（前端按括号解析）
                throw new ServiceException(HrErrorCode.HR_TALK_DUPLICATE_UNCONFIRMED,
                        employee.getEmployeeName(), String.join(",", duplicateCodes));
            }
        }
        // 2. 组装实体与冗余字段，预生成主键后取编号（编号服务 billId 非空约束）
        HrTalkTask task = buildTask(reqVo, simpleUser);
        // 新增保存人员及部门快照，待面谈可修改，开始后锁定。
        task.setIntervieweeId(employee.getId());
        task.setIntervieweeName(employee.getEmployeeName());
        task.setIntervieweeUserId(employee.getUserId());
        task.setDeptId(reqVo.getDeptId());
        SysDept dept = sysDeptMapper.selectById(reqVo.getDeptId());
        task.setDeptName(dept != null ? dept.getDeptName() : null);
        task.setId(IdWorker.getId());
        task.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.HR_TALK, BizSourceBillTypeEnum.HR_TALK,
                task.getId(), null, simpleUser.getOrgId(), simpleUser.getTenantId())));
        // 3. 保存主表与子表，关联附件，写新增操作记录
        this.save(task);
        saveChildren(task.getId(), reqVo);
        if (reqVo.getFileReq() != null) {
            sysFileService.updateFileRelated(reqVo.getFileReq(), task.getId());
        }
        hrTalkOperateRecordService.recordCreate(task);
        // 动态时间线：谁创建了面谈（同会议 FIRST_CONFERENCE_DYNAMIC 口径）
        hrTalkCommentService.insertDynamic(task.getId(),
                simpleUser.getRealName() + "创建了面谈", simpleUser);
        log.info("新增面谈任务完成, id={}, code={}, intervieweeId={}", task.getId(), task.getCode(), task.getIntervieweeId());
        return hrTalkTaskService.detail(task.getId());
    }

    /**
     * 查询面谈编辑工作台详情，并校验修改按钮权限、任务状态和单据操作权限。
     *
     * @param id 面谈任务id
     * @return 可编辑的面谈任务详情
     * @throws ServiceException 权限不足、任务状态不允许或任务不可见时抛出
     */
    public HrTalkTaskDetailRespVo editDetail(Long id) {
        // 1. 先校验修改按钮权限，详情查询负责可见性及单据操作权限计算
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        HrTalkTaskDetailRespVo detail = hrTalkTaskService.detail(id);
        // 2. 状态与操作权限使用独立错误码，前端可分别提示
        if (!HrTalkStatusEnum.WAIT_TALK.getVal().equals(detail.getStatus())
                && !HrTalkStatusEnum.TALKING.getVal().equals(detail.getStatus())) {
            throw new ServiceException(HrErrorCode.HR_TALK_UPDATE_STATUS_ERROR);
        }
        if (!Boolean.TRUE.equals(detail.getEditPermission())) {
            throw new ServiceException(HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        }
        return detail;
    }

    /**
     * 查询面谈详情，并校验查看或修改按钮权限及数据可见性。
     *
     * @param id 面谈任务id
     * @return 面谈任务详情
     */
    public HrTalkTaskDetailRespVo viewDetail(Long id) {
        if (!HrTalkPermissionUtil.hasPermission("hr:talk:task:detail")
                && !HrTalkPermissionUtil.hasPermission("hr:talk:task:update")) {
            throw new ServiceException(HrErrorCode.HR_TALK_VIEW_PERMISSION_DENIED);
        }
        return hrTalkTaskService.detail(id);
    }

    /**
     * 编辑面谈任务，待面谈可修改被面谈人和部门，进行中保留身份快照，保存不改变状态。
     *
     * @param reqVo 任务信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer update(HrTalkTaskUpsertVo reqVo) {
        log.info("修改面谈任务开始, id={}", reqVo.getId());
        // 1. 校验任务存在、状态与操作权限
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getId());
        checkEditStatusAndPermission(task, simpleUser);
        // 待面谈按新选档案校验；进行中沿用身份快照，不重查当前员工或部门。
        HrEmployeeFileBase employee = HrTalkStatusEnum.WAIT_TALK.getVal().equals(task.getStatus())
                ? validateInterviewee(reqVo) : null;
        boolean allowEmptyPlanTime = task.getTriggerRuleId() != null
                && HrTalkStatusEnum.WAIT_TALK.getVal().equals(task.getStatus());
        validateUpsert(reqVo, employee != null ? employee.getUserId() : task.getIntervieweeUserId(), allowEmptyPlanTime);
        // 2. 编辑前快照（diff 依据：主表/参与人/附件；关联项改为即时绑定，不随编辑提交），更新主表业务字段（编号/状态/创建人/组织/取消信息/自动来源不随编辑变更）
        List<HrTalkAttendee> oldAttendees = hrTalkAttendeeMapper.selectList(new LambdaQueryWrapper<HrTalkAttendee>()
                .eq(HrTalkAttendee::getTalkId, task.getId()));
        List<String> oldFileNames = queryFileNames(task.getId(), reqVo.getFileReq());
        HrTalkTask update = buildTask(reqVo, simpleUser);
        LambdaUpdateWrapper<HrTalkTask> updateWrapper = new LambdaUpdateWrapper<HrTalkTask>()
                .eq(HrTalkTask::getId, task.getId())
                .eq(HrTalkTask::getStatus, task.getStatus());
        if (employee != null) {
            SysDept dept = sysDeptMapper.selectById(reqVo.getDeptId());
            // 显式更新允许清空未绑定账号，避免 MyBatis-Plus 忽略 null 后残留原员工账号。
            updateWrapper.set(HrTalkTask::getIntervieweeId, employee.getId())
                    .set(HrTalkTask::getIntervieweeName, employee.getEmployeeName())
                    .set(HrTalkTask::getIntervieweeUserId, employee.getUserId())
                    .set(HrTalkTask::getDeptId, reqVo.getDeptId())
                    .set(HrTalkTask::getDeptName, dept != null ? dept.getDeptName() : null);
        }
        update.setId(task.getId());
        update.setCode(task.getCode());
        update.setStatus(task.getStatus());
        update.setCreateName(task.getCreateName());
        update.setOrgId(task.getOrgId());
        // 先确认状态未变化再重建子表，阻止晚到的待面谈编辑覆盖已开始的任务。
        if (!this.update(update, updateWrapper)) {
            log.warn("修改面谈任务状态已变化, id={}, expectedStatus={}", task.getId(), task.getStatus());
            throw new ServiceException(HrErrorCode.DATA_CHANGED);
        }
        // 3. 参与人子表重写（先删旧行再插新行）并刷新附件关联
        rewriteAttendees(task.getId(), reqVo);
        if (reqVo.getFileReq() != null) {
            sysFileService.updateFileRelated(reqVo.getFileReq(), task.getId());
        }
        // 4. 字段级 diff 操作记录（R-08：每个变化字段单独一条记录，多字段多行展示；关联项变更由绑定/解绑接口留痕）
        HrTalkTask after = this.getById(task.getId());
        List<String> details = buildUpdateDetails(task, after, oldAttendees, oldFileNames, reqVo);
        hrTalkOperateRecordService.recordUpdate(after, details);
        log.info("修改面谈任务完成, id={}", task.getId());
        return 1;
    }

    /**
     * 绑定关联对象（即时生效，同会议 rative/insert 口径；仅待面谈/进行中且具修改权限）
     *
     * @param reqVo 绑定入参（面谈id/关联类型/关联对象id）
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer insertRelation(HrTalkRelationActionReqVo reqVo) {
        // 1. 校验任务存在、状态与操作权限（同编辑口径，含创建人）
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getTalkId());
        checkEditStatusAndPermission(task, simpleUser);
        // 2. 关联类型与关联对象校验（对象须存在且未删除，防绕过前端提交无效对象）
        validateRelationType(reqVo.getRelationType());
        if (!hrTalkRelationQueryService.relationTargetExists(reqVo.getRelationType(), reqVo.getRelationId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_RELATION_NOT_EXISTS);
        }
        // 3. 重复关联拦截（同一面谈同一对象仅允许一条）
        Long exists = hrTalkRelationMapper.selectCount(new LambdaQueryWrapper<HrTalkRelation>()
                .eq(HrTalkRelation::getTalkId, task.getId())
                .eq(HrTalkRelation::getRelationType, reqVo.getRelationType())
                .eq(HrTalkRelation::getRelationId, reqVo.getRelationId()));
        if (exists != null && exists > 0) {
            throw new ServiceException(HrErrorCode.HR_TALK_RELATION_EXISTS);
        }
        // 4. 写入关联行并留痕（"关联类型-绑定关联-对象编号"单行留痕）
        HrTalkRelation relation = buildRelation(task, reqVo);
        try {
            hrTalkRelationMapper.insert(relation);
        } catch (DuplicateKeyException e) {
            // 查重与插入之间仍可能并发绑定，仅将关联唯一键冲突转换为已有业务提示。
            if (StringUtils.containsIgnoreCase(e.getMostSpecificCause().getMessage(), "uk_talk_rel")) {
                throw new ServiceException(HrErrorCode.HR_TALK_RELATION_EXISTS);
            }
            throw e;
        }
        recordOperate(task, relationOperateDetail(relation, task.getOrgId(), true));
        log.info("面谈关联对象绑定完成, talkId={}, relationType={}, relationId={}", task.getId(), reqVo.getRelationType(), reqVo.getRelationId());
        return 1;
    }

    /**
     * 解绑关联对象（即时生效，物理删除释放唯一键；仅待面谈/进行中且具修改权限）
     *
     * @param reqVo 解绑入参（面谈id/关联类型/关联对象id）
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer deleteRelation(HrTalkRelationActionReqVo reqVo) {
        // 1. 校验任务存在、状态与操作权限（同编辑口径，含创建人）
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getTalkId());
        checkEditStatusAndPermission(task, simpleUser);
        // 2. 物理删除（逻辑删除会占用 uk_talk_rel 唯一键导致无法重新绑定）
        int rows = hrTalkRelationMapper.physicalDeleteRelation(task.getId(), reqVo.getRelationType(), reqVo.getRelationId());
        if (rows == 0) {
            log.warn("面谈关联对象解绑未命中, talkId={}, relationType={}, relationId={}",
                    task.getId(), reqVo.getRelationType(), reqVo.getRelationId());
            return 0;
        }
        // 3. 留痕（"关联类型-解除关联-对象编号"单行留痕；仅删关联行，目标对象未删、编号仍可换算）
        recordOperate(task, relationOperateDetail(buildRelation(task, reqVo), task.getOrgId(), false));
        log.info("面谈关联对象解绑完成, talkId={}, relationType={}, relationId={}", task.getId(), reqVo.getRelationType(), reqVo.getRelationId());
        return 1;
    }

    /**
     * 批量删除面谈任务（仅待面谈/已取消且未被面谈人签字；物理删除级联；操作记录留痕；
     * 操作人=创建人本人及其直属/分属上级链 ∪ 主谈人及其直属/分属上级链 ∪ 组织总经理）
     *
     * @param ids 任务id集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return 0;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 1. 逐条校验（与删除前置校验 checkDelete 完全同口径）
        List<HrTalkTask> tasks = validateForDelete(ids);
        // 2. 物理删除级联（B3：主表+旁听+关联+签字+附件；操作记录及生成记录保留审计），保留已发送消息
        physicalCascadeDelete(ids);
        // 3. 删除留痕（A3：操作记录中编号置灰的数据支撑）
        hrTalkOperateRecordService.recordDelete(tasks, simpleUser);
        log.info("物理删除面谈任务完成, ids={}", ids);
        return 1;
    }

    /**
     * 删除前置校验（前端删除确认框弹出前预检，与 delete 完全同口径：按钮权限 + 逐条身份/状态/签字；
     * 不通过直接抛对应错误码，无删除权限提示为"您没有删除面谈任务的权限"72646，实现提示前置）
     *
     * @param ids 任务id集合
     * @return 全部可删返回 true
     */
    public Boolean checkDelete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Boolean.FALSE;
        }
        validateForDelete(ids);
        return Boolean.TRUE;
    }

    /**
     * 删除校验公共段（delete 与 checkDelete 共用）：按钮权限 + 逐条身份/状态/签字校验（整批拦截）
     *
     * @param ids 任务id集合
     * @return 校验通过的待删任务集合
     */
    private List<HrTalkTask> validateForDelete(List<Long> ids) {
        checkButtonPermission("hr:talk:task:delete", HrErrorCode.HR_TALK_DELETE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<HrTalkTask> tasks = new ArrayList<>(ids.size());
        // 创建人上级资格沿用编辑口径，批量删除在循环外统一查询下属账号。
        Set<Long> editSubordinateUserIds = permissionQueryService.listEditSubordinateUserIds(
                simpleUser.getOrgId(), simpleUser.getUserId());
        // 1. 逐条校验状态、签字与操作权限（混选状态文案：已完成不可删、已签字不可删、进行中/待确认先取消；整批拦截）
        for (Long id : ids) {
            HrTalkTask task = requireExists(id);
            // 删除无权限提示统一为"您没有删除面谈任务的权限"(72646)
            checkOperatePermission(task, simpleUser, HrErrorCode.HR_TALK_DELETE_BUTTON_PERMISSION_DENIED, editSubordinateUserIds);
            Integer status = task.getStatus();
            if (HrTalkStatusEnum.FINISHED.getVal().equals(status)) {
                throw new ServiceException(HrErrorCode.HR_TALK_FINISH_DELETE_ERROR);
            }
            // 已签字校验先于状态校验：被面谈人已签字后取消被 72685 拦截（A2），此时提示"先取消"是死路文案，须直接给"已签字不可删除"
            if (hrTalkTaskService.intervieweeSigned(id)) {
                throw new ServiceException(HrErrorCode.HR_TALK_DELETE_AFTER_SIGNED);
            }
            if (!HrTalkStatusEnum.WAIT_TALK.getVal().equals(status)
                    && !HrTalkStatusEnum.CANCELED.getVal().equals(status)) {
                throw new ServiceException(HrErrorCode.HR_TALK_DELETE_AFTER_CANCEL_ERROR);
            }
            tasks.add(task);
        }
        return tasks;
    }

    /**
     * 物理删除级联（手写 DELETE 绕开 @TableLogic；TD-8）。
     * 生成记录保留；同次提交不重复生成，撤回再提交仍按新提交时刻及未完成任务判定。
     */
    private void physicalCascadeDelete(List<Long> ids) {
        hrTalkTaskMapper.physicalDeleteAttendees(ids);
        hrTalkTaskMapper.physicalDeleteRelations(ids);
        hrTalkTaskMapper.physicalDeleteSignRecords(ids);
        hrTalkTaskMapper.physicalDeleteComments(ids);
        sysFileService.deleteFileByObjIds(ids);
        hrTalkTaskMapper.physicalDeleteTasks(ids);
    }

    /**
     * 开始面谈（待面谈或未签字的待确认 → 进行中）
     *
     * @param reqVo 操作请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer start(HrTalkActionReqVo reqVo) {
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getId());
        checkStatusAndPermission(task, simpleUser, HrErrorCode.HR_TALK_START_STATUS_ERROR,
                HrTalkStatusEnum.WAIT_TALK, HrTalkStatusEnum.WAIT_CONFIRM);
        boolean returningFromConfirm = Objects.equals(task.getStatus(), HrTalkStatusEnum.WAIT_CONFIRM.getVal());
        if (returningFromConfirm && hrTalkTaskService.intervieweeSigned(task.getId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_START_STATUS_ERROR);
        }
        // 首次开始须补齐自动任务的计划时间和地点；待确认退回不重新校验。
        if (!returningFromConfirm) {
            validatePlanAndPlace(task);
        }
        HrTalkStatusEnum fromStatus = returningFromConfirm ? HrTalkStatusEnum.WAIT_CONFIRM : HrTalkStatusEnum.WAIT_TALK;
        casUpdateStatus(task, HrTalkStatusEnum.TALKING, returningFromConfirm ? null : new Date(), null);
        recordStatusChange(task, fromStatus, HrTalkStatusEnum.TALKING);
        log.info("开始面谈完成, id={}, fromStatus={}, actualStartTimeUpdated={}",
                task.getId(), fromStatus.getVal(), !returningFromConfirm);
        return 1;
    }

    /**
     * 完成面谈（进行中 → 已完成，仅未勾选需要签字确认；校验计划时间和地点；写入实际结束时间）
     *
     * @param reqVo 操作请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer finish(HrTalkActionReqVo reqVo) {
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getId());
        checkStatusAndPermission(task, simpleUser, HrErrorCode.HR_TALK_FINISH_STATUS_ERROR, HrTalkStatusEnum.TALKING);
        // 完成路径仅限未开启签字确认的任务（已开启的必须走提交签字确认）
        if (Objects.equals(task.getNeedSign(), NEED_SIGN_YES)) {
            throw new ServiceException(HrErrorCode.HR_TALK_NEED_SIGN_CONFIRM_FIRST);
        }
        // 状态切换不要求面谈记录（面谈记录任何情况下都允许为空）；仅校验计划时间与地点
        validatePlanAndPlace(task);
        casUpdateStatus(task, HrTalkStatusEnum.FINISHED, null, new Date());
        recordStatusChange(task, HrTalkStatusEnum.TALKING, HrTalkStatusEnum.FINISHED);
        log.info("完成面谈完成, id={}, 实际结束时间已写入", task.getId());
        return 1;
    }

    /**
     * 提交签字确认（进行中 → 待确认，仅已勾选需要签字确认；计划时间地点校验 + 账号绑定校验，面谈记录允许为空）
     *
     * @param reqVo 操作请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer submitConfirm(HrTalkActionReqVo reqVo) {
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getId());
        checkStatusAndPermission(task, simpleUser, HrErrorCode.HR_TALK_SUBMIT_STATUS_ERROR, HrTalkStatusEnum.TALKING);
        // 提交路径仅限已开启签字确认的任务
        if (!Objects.equals(task.getNeedSign(), NEED_SIGN_YES)) {
            throw new ServiceException(HrErrorCode.HR_TALK_NOT_NEED_SIGN);
        }
        // 面谈记录允许为空，提交仅校验计划时间与地点
        validatePlanAndPlace(task);
        // 被面谈人未绑定账号无法签字，必须拦截（入职建档案不绑定账号的真实业务漏洞）
        if (task.getIntervieweeUserId() == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWEE_NO_ACCOUNT);
        }
        casUpdateStatus(task, HrTalkStatusEnum.WAIT_CONFIRM, null, null);
        // 提交动作写签字记录（保证确认记录弹窗时间线完整）
        saveSignRecord(task, simpleUser, HrTalkSignRoleEnum.INTERVIEWER,
                HrTalkSignActionEnum.SUBMIT_CONFIRM, null, null);
        recordStatusChange(task, HrTalkStatusEnum.TALKING, HrTalkStatusEnum.WAIT_CONFIRM);
        // 通知被面谈人签字（消息失败不影响业务事务，照会议范式）
        pushMessage(MessageKeyEnum.HR_TALK_SIGN_CONFIRM_MSG, task, List.of(task.getIntervieweeUserId()), simpleUser);
        log.info("提交签字确认完成, id={}", task.getId());
        return 1;
    }

    /**
     * 取消面谈（待面谈/进行中/尚无人签字的待确认 → 已取消，必填原因；被面谈人已签字拦截 A2；
     * 操作人=创建人及其直属/分属上级链 ∪ 主谈人及其直属/分属上级链 ∪ 组织总经理）
     *
     * @param reqVo 取消请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer cancel(HrTalkCancelReqVo reqVo) {
        checkButtonPermission("hr:talk:task:update", HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getId());
        checkStatusAndPermission(task, simpleUser, HrErrorCode.HR_TALK_CANCEL_STATUS_ERROR,
                HrTalkStatusEnum.WAIT_TALK, HrTalkStatusEnum.TALKING, HrTalkStatusEnum.WAIT_CONFIRM);
        // "尚无人签字"才可取消：被面谈人已签字后双方都不能取消（A2）
        if (hrTalkTaskService.intervieweeSigned(task.getId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_CANCEL_AFTER_SIGNED);
        }
        HrTalkStatusEnum fromStatus = HrTalkStatusEnum.getByVal(task.getStatus());
        // 1. CAS 状态更新 + 取消信息落表（仿会议 cancelConference）
        casUpdateStatus(task, HrTalkStatusEnum.CANCELED, null, null);
        HrTalkTask update = new HrTalkTask();
        update.setId(task.getId());
        update.setCancelReason(reqVo.getCancelReason());
        update.setCancelBy(simpleUser.getUserId());
        this.updateById(update);
        // 2. 操作记录：状态变化明细 + 取消原因（R-08）
        recordStatusChange(task, fromStatus, HrTalkStatusEnum.CANCELED, reqVo.getCancelReason());
        // 3. 取消通知：被面谈人、主谈人（非操作人）各收一条，保留此前已发送消息
        List<Long> cancelToIds = new ArrayList<>(2);
        if (task.getIntervieweeUserId() != null && !Objects.equals(task.getIntervieweeUserId(), simpleUser.getUserId())) {
            cancelToIds.add(task.getIntervieweeUserId());
        }
        if (task.getInterviewerId() != null && !Objects.equals(task.getInterviewerId(), simpleUser.getUserId())
                && !cancelToIds.contains(task.getInterviewerId())) {
            cancelToIds.add(task.getInterviewerId());
        }
        if (CollUtil.isNotEmpty(cancelToIds)) {
            pushMessage(MessageKeyEnum.HR_TALK_CANCEL_MSG, task, cancelToIds, simpleUser);
        }
        log.info("取消面谈完成, id={}, reason={}", task.getId(), reqVo.getCancelReason());
        return 1;
    }

    /**
     * 签字/驳回（服务端强制被面谈人先签；主谈人后签完成并写实际结束时间；签字落签章快照 B10）
     *
     * @param reqVo 签字请求
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer sign(HrTalkSignReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrTalkTask task = requireExists(reqVo.getId());
        hrTalkTaskService.checkNotAttendee(task.getId(), task.getCreateBy(), simpleUser.getUserId());
        // 1. 任务必须处于待确认
        if (!HrTalkStatusEnum.WAIT_CONFIRM.getVal().equals(task.getStatus())) {
            throw new ServiceException(HrErrorCode.HR_TALK_SUBMIT_STATUS_ERROR);
        }
        boolean isInterviewee = Objects.equals(task.getIntervieweeUserId(), simpleUser.getUserId());
        boolean isInterviewer = Objects.equals(task.getInterviewerId(), simpleUser.getUserId());
        boolean isSign = HrTalkSignActionEnum.SIGN.getVal().equals(reqVo.getActionType());
        boolean isReject = HrTalkSignActionEnum.REJECT.getVal().equals(reqVo.getActionType());
        // 2. 按角色与动作分支处理
        if (isReject) {
            return handleReject(task, reqVo, simpleUser, isInterviewee);
        }
        if (isSign && isInterviewee) {
            // 防重：被面谈人已签字后不可重复签字（避免产生重复确认记录，R-06）
            if (hrTalkTaskService.intervieweeSigned(task.getId())) {
                throw new ServiceException(HrErrorCode.HR_TALK_ALREADY_SIGNED);
            }
            // 被面谈人先签：写记录（含签章快照）并通知主谈人
            saveSignRecord(task, simpleUser, HrTalkSignRoleEnum.INTERVIEWEE,
                    HrTalkSignActionEnum.SIGN, null, loadSealUrl(simpleUser.getUserId()));
            recordOperate(task, "被面谈人已签字确认");
            // 签字动作写动态时间线（需求方反馈：签字需在动态中可见）
            hrTalkCommentService.insertDynamic(task.getId(), simpleUser.getRealName() + "完成了签字确认", simpleUser);
            pushMessage(MessageKeyEnum.HR_TALK_SIGNED_MSG, task, List.of(task.getInterviewerId()), simpleUser);
            log.info("被面谈人签字完成, id={}", task.getId());
            return 1;
        }
        if (isSign && isInterviewer) {
            return handleInterviewerSign(task, simpleUser);
        }
        // 既非被面谈人也非主谈人（或非签字/驳回动作），拒绝非当事人操作（不做代签）
        throw new ServiceException(HrErrorCode.HR_TALK_SIGN_PARTY_ONLY);
    }

    /**
     * 处理驳回：仅被面谈人可驳回，原因必填，任务回进行中
     */
    private Integer handleReject(HrTalkTask task, HrTalkSignReqVo reqVo, SimpleUserInfo simpleUser, boolean isInterviewee) {
        if (!isInterviewee) {
            throw new ServiceException(HrErrorCode.HR_TALK_SIGN_ROLE_ERROR);
        }
        if (StringUtils.isBlank(reqVo.getRejectReason())) {
            throw new ServiceException(HrErrorCode.HR_TALK_REJECT_REASON_REQUIRED);
        }
        casUpdateStatus(task, HrTalkStatusEnum.TALKING, null, null);
        saveSignRecord(task, simpleUser, HrTalkSignRoleEnum.INTERVIEWEE,
                HrTalkSignActionEnum.REJECT, reqVo.getRejectReason(), null);
        recordStatusChange(task, HrTalkStatusEnum.WAIT_CONFIRM, HrTalkStatusEnum.TALKING, reqVo.getRejectReason());
        // 驳回后通知主谈人（R-06：消息含面谈编号与驳回原因，编号可跳转任务详情），主谈人修改后可再次提交确认
        pushMessage(MessageKeyEnum.HR_TALK_REJECT_MSG, task, List.of(task.getInterviewerId()), simpleUser,
                task.getCode(), reqVo.getRejectReason());
        log.info("面谈驳回完成, id={}, reason={}", task.getId(), reqVo.getRejectReason());
        return 1;
    }

    /**
     * 处理主谈人签字：校验被面谈人已签后完成任务（写实际结束时间，4d）
     */
    private Integer handleInterviewerSign(HrTalkTask task, SimpleUserInfo simpleUser) {
        Long signed = hrTalkSignRecordMapper.selectCount(new LambdaQueryWrapper<HrTalkSignRecord>()
                .eq(HrTalkSignRecord::getTalkId, task.getId())
                .eq(HrTalkSignRecord::getSignRole, HrTalkSignRoleEnum.INTERVIEWEE.getVal())
                .eq(HrTalkSignRecord::getActionType, HrTalkSignActionEnum.SIGN.getVal()));
        if (signed == null || signed == 0) {
            throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWEE_NOT_SIGNED);
        }
        saveSignRecord(task, simpleUser, HrTalkSignRoleEnum.INTERVIEWER,
                HrTalkSignActionEnum.SIGN, null, loadSealUrl(simpleUser.getUserId()));
        // 签字动作写动态时间线（与 recordStatusChange 的状态动态并存）
        hrTalkCommentService.insertDynamic(task.getId(), simpleUser.getRealName() + "完成了签字确认", simpleUser);
        casUpdateStatus(task, HrTalkStatusEnum.FINISHED, null, new Date());
        recordStatusChange(task, HrTalkStatusEnum.WAIT_CONFIRM, HrTalkStatusEnum.FINISHED);
        // 完成通知被面谈人（结果闭环：被面谈人先签字等待最终结果）
        pushMessage(MessageKeyEnum.HR_TALK_FINISH_MSG, task, List.of(task.getIntervieweeUserId()), simpleUser);
        log.info("主谈人签字完成, 面谈任务已完成, id={}, 实际结束时间已写入", task.getId());
        return 1;
    }

    /**
     * 实时取签字人签章，无签章或查询失败时拒绝签字，签字时落快照留证。
     *
     * @param userId 签字人账号 id
     * @return 非空签章路径
     * @throws ServiceException 未取得签章时拒绝确认
     */
    private String loadSealUrl(Long userId) {
        String sealUrl = null;
        try {
            sealUrl = sysUserService.getElectronicSignature(userId);
        } catch (Exception e) {
            log.warn("签章查询失败, 拒绝签字, userId={}", userId, e);
        }
        if (StringUtils.isBlank(sealUrl)) {
            throw new ServiceException(HrErrorCode.HR_TALK_SEAL_REQUIRED);
        }
        return sealUrl;
    }

    /**
     * 新增/编辑共用内容校验：按传入的档案账号或任务账号快照校验身份互斥。
     *
     * @param reqVo 面谈新增/编辑参数
     * @param intervieweeUserId 被面谈人绑定账号，新增和待面谈取所选档案，进行中取任务快照
     */
    private void validateUpsert(HrTalkTaskUpsertVo reqVo, Long intervieweeUserId, boolean allowEmptyPlanTime) {
        if (!allowEmptyPlanTime || reqVo.getPlanStartTime() != null || reqVo.getPlanEndTime() != null) {
            validatePlanTime(reqVo.getPlanStartTime(), reqVo.getPlanEndTime());
        }
        // 0. 场景固定 11 值（B8①），防绕过前端直传非法值
        if (HrTalkSceneEnum.getByVal(reqVo.getScene()) == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_SCENE_INVALID);
        }
        // 2. 主谈人不能与被面谈人相同（已绑定账号时比对拦截；未绑定无法比对放行）
        if (intervieweeUserId != null && intervieweeUserId.equals(reqVo.getInterviewerId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWER_SAME_AS_INTERVIEWEE);
        }
        // 2.1 被面谈人不能为当前登录用户（产品定案 2026-10-22）：被面谈人视角详情强制隐藏"更多设置"，
        // 创建人=被面谈人时本人也看不到内部设置，故保存侧拦截自谈（已绑定账号时比对；未绑定无法比对放行）
        if (intervieweeUserId != null
                && intervieweeUserId.equals(SecurityUtil.getSimpleUser().getUserId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWEE_IS_SELF);
        }
        // 参与人使用账号 ID，被面谈人使用员工档案 ID，必须通过档案绑定账号比对。
        if (JHLongUtil.isNotNullOrZero(intervieweeUserId) && CollUtil.isNotEmpty(reqVo.getAttendees())
                && reqVo.getAttendees().stream().filter(Objects::nonNull)
                .anyMatch(attendee -> Objects.equals(intervieweeUserId, attendee.getUserId()))) {
            throw new ServiceException(HrErrorCode.HR_TALK_ATTENDEE_SAME_AS_INTERVIEWEE);
        }
        // 2.6 参与人不能与主谈人相同（两者均为账号 ID，直接比对）；主谈人若被同时登记为参与人，
        // 会因"参与人身份优先"（R-02）在详情/列表被置为只读，连本人也无法开始或取消面谈，故保存即拦截
        if (JHLongUtil.isNotNullOrZero(reqVo.getInterviewerId()) && CollUtil.isNotEmpty(reqVo.getAttendees())
                && reqVo.getAttendees().stream().filter(Objects::nonNull)
                .anyMatch(attendee -> Objects.equals(reqVo.getInterviewerId(), attendee.getUserId()))) {
            throw new ServiceException(HrErrorCode.HR_TALK_ATTENDEE_SAME_AS_INTERVIEWER);
        }
        // 2.7 主谈人与参与人账号须启用（禁用/删除即拦截保存，R-13 保存校验）
        validateAccountsEnabled(reqVo.getInterviewerId(), reqVo.getAttendees());
    }

    /**
     * 新增及待面谈编辑时校验员工档案、员工数据权限及所属部门，所有员工状态均可选择。
     *
     * @param reqVo 新增或待面谈编辑参数
     * @return 用于保存身份快照的员工档案
     */
    private HrEmployeeFileBase validateInterviewee(HrTalkTaskUpsertVo reqVo) {
        HrEmployeeFileBase employee = hrTalkTaskService.getEmployeeById(reqVo.getIntervieweeId());
        if (employee == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWEE_LEFT);
        }
        validateIntervieweeInScope(reqVo.getIntervieweeId());
        if (reqVo.getDeptId() == null || !listEmployeeDeptIds(employee).contains(reqVo.getDeptId())) {
            throw new ServiceException(HrErrorCode.HR_TALK_DEPT_NOT_MATCH);
        }
        return employee;
    }

    /**
     * 被面谈人必须在当前操作人的员工数据权限范围内（R-选人范围）
     *
     * <p>复用员工档案数据权限服务生成权限条件（总经理全量/部门及下属/主管下属/自定义人员等），
     * 再用与候选下拉同一 SQL（getEmployeeFileForRelationSelect）限定员工 id 查询，
     * 查不到即视为超出可选范围，保证保存校验与下拉候选口径一致，防止绕过前端直接提交越权档案。
     *
     * @param intervieweeId 被面谈人员工档案id
     */
    private void validateIntervieweeInScope(Long intervieweeId) {
        HrEmployeeFileSelectReqVo selectReqVo = new HrEmployeeFileSelectReqVo();
        selectReqVo.setEmployeeId(intervieweeId);
        // 与候选下拉一致，不限制员工状态，仅校验组织及员工数据权限。
        hrEmployeePermissionService.applyPermissionForSelect(selectReqVo, SecurityUtil.getUser());
        List<HrEmployeeFileSelectRespVo> employees = hrEmployeeFileMapper.getEmployeeFileForRelationSelect(selectReqVo);
        if (CollUtil.isEmpty(employees)) {
            throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWEE_NOT_IN_SCOPE);
        }
    }

    /**
     * 主谈人与参与人账号启用校验（R-13 保存校验：账号被禁用或已删除即拦截保存；
     * 已删除账号查不到行，姓名回退入参冗余或账号 id 展示）
     */
    private void validateAccountsEnabled(Long interviewerId, List<HrTalkAttendeeVo> attendees) {
        // 1. 批量预载账号行（@TableLogic 过滤已删除账号，查不到即视为已删除；user_status=1 禁用）
        Set<Long> userIds = new HashSet<>();
        if (JHLongUtil.isNotNullOrZero(interviewerId)) {
            userIds.add(interviewerId);
        }
        if (CollUtil.isNotEmpty(attendees)) {
            attendees.stream().filter(Objects::nonNull)
                    .filter(attendee -> JHLongUtil.isNotNullOrZero(attendee.getUserId()))
                    .forEach(attendee -> userIds.add(attendee.getUserId()));
        }
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, SysUser> userMap = sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getUserId, user -> user, (a, b) -> a));
        // 2. 主谈人校验
        if (JHLongUtil.isNotNullOrZero(interviewerId)) {
            SysUser interviewer = userMap.get(interviewerId);
            if (interviewer == null || Integer.valueOf(1).equals(interviewer.getUserStatus())) {
                throw new ServiceException(HrErrorCode.HR_TALK_INTERVIEWER_DISABLED,
                        interviewer != null ? interviewer.getRealName() : String.valueOf(interviewerId));
            }
        }
        // 3. 参与人逐个校验
        if (CollUtil.isEmpty(attendees)) {
            return;
        }
        for (HrTalkAttendeeVo attendee : attendees) {
            if (attendee == null || !JHLongUtil.isNotNullOrZero(attendee.getUserId())) {
                continue;
            }
            SysUser user = userMap.get(attendee.getUserId());
            if (user == null || Integer.valueOf(1).equals(user.getUserStatus())) {
                throw new ServiceException(HrErrorCode.HR_TALK_ATTENDEE_DISABLED,
                        user != null ? user.getRealName()
                                : StringUtils.defaultIfBlank(attendee.getUserName(), String.valueOf(attendee.getUserId())));
            }
        }
    }

    /**
     * 仅查询员工档案关联的有效部门，不回退绑定账号部门，与面谈员工下拉口径一致。
     *
     * @param employee 被面谈人员工档案
     * @return 员工档案所属部门 id 集合
     */
    private List<Long> listEmployeeDeptIds(HrEmployeeFileBase employee) {
        List<Long> deptIds = employeeFileDeptPostMapper
                .selectByEmployeeIds(Collections.singletonList(employee.getId())).stream()
                .map(HrEmployeeFileDeptPost::getDeptId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(deptIds)) {
            return deptIds;
        }
        return sysDeptMapper.selectBatchIds(deptIds).stream()
                .map(SysDept::getDeptId)
                .collect(Collectors.toList());
    }

    /**
     * 计划时间校验：起止均必填且结束必须晚于开始（严格大于，相等同样拦截）
     *
     * @param planStartTime 计划开始时间
     * @param planEndTime   计划结束时间
     */
    private void validatePlanTime(Date planStartTime, Date planEndTime) {
        if (planStartTime == null || planEndTime == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_PLAN_TIME_REQUIRED);
        }
        if (!planEndTime.after(planStartTime)) {
            throw new ServiceException(HrErrorCode.HR_TALK_PLAN_END_AFTER_START);
        }
    }

    /**
     * 组装可编辑业务字段及主谈人姓名，身份与部门快照由新增/编辑入口单独赋值。
     */
    private HrTalkTask buildTask(HrTalkTaskUpsertVo reqVo, SimpleUserInfo simpleUser) {
        HrTalkTask task = new HrTalkTask();
        task.setScene(reqVo.getScene());
        task.setStatus(HrTalkStatusEnum.WAIT_TALK.getVal());
        task.setInterviewerId(reqVo.getInterviewerId());
        task.setPlanStartTime(reqVo.getPlanStartTime());
        task.setPlanEndTime(reqVo.getPlanEndTime());
        task.setPlace(reqVo.getPlace());
        task.setRecordContent(reqVo.getRecordContent());
        task.setHighRisk(reqVo.getHighRisk() != null ? reqVo.getHighRisk() : 0);
        task.setNeedSign(reqVo.getNeedSign() != null ? reqVo.getNeedSign() : 0);
        task.setOrgId(simpleUser.getOrgId());
        task.setCreateName(simpleUser.getRealName());
        SysUser interviewer = sysUserMapper.selectById(reqVo.getInterviewerId());
        task.setInterviewerName(interviewer != null ? interviewer.getRealName() : null);
        return task;
    }

    /**
     * 组装编辑字段级变更明细（R-08：每个变化字段一行"字段名：前值 → 后值"；一行一条记录多行展示）
     */
    private List<String> buildUpdateDetails(HrTalkTask before, HrTalkTask after,
                                            List<HrTalkAttendee> oldAttendees,
                                            List<String> oldFileNames, HrTalkTaskUpsertVo reqVo) {
        List<String> lines = new ArrayList<>();
        appendDiff(lines, "面谈场景", sceneName(before.getScene()), sceneName(after.getScene()));
        appendDiff(lines, "所属部门", before.getDeptName(), after.getDeptName());
        appendDiff(lines, "被面谈人", before.getIntervieweeName(), after.getIntervieweeName());
        appendDiff(lines, "主谈人", before.getInterviewerName(), after.getInterviewerName());
        appendDiff(lines, "计划开始时间", formatTime(before.getPlanStartTime()), formatTime(after.getPlanStartTime()));
        appendDiff(lines, "计划结束时间", formatTime(before.getPlanEndTime()), formatTime(after.getPlanEndTime()));
        appendDiff(lines, "面谈地点", before.getPlace(), after.getPlace());
        appendDiff(lines, "设为高风险", yesNo(before.getHighRisk()), yesNo(after.getHighRisk()));
        appendDiff(lines, "需要签字确认", yesNo(before.getNeedSign()), yesNo(after.getNeedSign()));
        // 参与人：集合变化按姓名串展示
        String oldAttendeeNames = oldAttendees.stream().map(HrTalkAttendee::getUserName)
                .collect(Collectors.joining("、"));
        String newAttendeeNames = CollUtil.emptyIfNull(reqVo.getAttendees()).stream().map(HrTalkAttendeeVo::getUserName)
                .collect(Collectors.joining("、"));
        appendDiff(lines, "参与人", oldAttendeeNames, newAttendeeNames);
        // 附件：仅随本次提交变更时比对（fileReq 为空表示未动附件，编辑前名称集合为 null）；
        // 新增/删除逐文件单行留痕"附件-新增/删除-附件名称"
        if (oldFileNames != null) {
            appendFileChangeLines(lines, oldFileNames, queryFileNames(after.getId(), reqVo.getFileReq()));
        }
        return lines;
    }

    /**
     * 附件集合变更明细（新增在前、删除在后，同名文件按数量差逐条留痕"附件-新增/删除-附件名称"）
     *
     * @param lines    明细行集合
     * @param oldNames 编辑前附件名集合
     * @param newNames 编辑后附件名集合
     */
    private void appendFileChangeLines(List<String> lines, List<String> oldNames, List<String> newNames) {
        Map<String, Long> oldCounts = fileNameCounts(oldNames);
        Map<String, Long> newCounts = fileNameCounts(newNames);
        // 新增：新集合超出旧集合同名数量的部分
        for (String name : distinctNames(newNames)) {
            long added = newCounts.get(name) - oldCounts.getOrDefault(name, 0L);
            for (long i = 0; i < added; i++) {
                lines.add("附件-新增-" + name);
            }
        }
        // 删除：旧集合超出新集合同名数量的部分
        for (String name : distinctNames(oldNames)) {
            long removed = oldCounts.get(name) - newCounts.getOrDefault(name, 0L);
            for (long i = 0; i < removed; i++) {
                lines.add("附件-删除-" + name);
            }
        }
    }

    /**
     * 附件名去重（保持原集合顺序，逐文件留痕的遍历依据）
     */
    private List<String> distinctNames(List<String> names) {
        return CollUtil.emptyIfNull(names).stream().distinct().collect(Collectors.toList());
    }

    /**
     * 按附件名统计出现次数（附件新增/删除数量差依据）
     */
    private Map<String, Long> fileNameCounts(List<String> names) {
        return CollUtil.emptyIfNull(names).stream()
                .collect(Collectors.groupingBy(name -> name, Collectors.counting()));
    }

    /**
     * 查询任务当前附件名集合（fileReq 为空表示本次未动附件，返回 null 不参与 diff）
     */
    private List<String> queryFileNames(Long talkId, BizFileReq fileReq) {
        if (fileReq == null) {
            return null;
        }
        List<SysFile> files = sysFileService.queryFilesByObjIdAndType(talkId, fileReq.getObjType());
        return files.stream().map(SysFile::getFileRealName).collect(Collectors.toList());
    }

    /**
     * 组装关联项绑定/解绑操作详情（"关联任务/关联计划/关联会议-绑定关联/解除关联-对象编号"，编号经关联加载服务实时换算）
     *
     * @param relation 关联对象实体（类型+对象id）
     * @param orgId    组织id（换算任务/计划负责人用）
     * @param bind     true=绑定关联，false=解除关联
     * @return 操作详情
     */
    private String relationOperateDetail(HrTalkRelation relation, Long orgId, boolean bind) {
        HrTalkRelationRespVo respVo = CollUtil.getFirst(
                hrTalkRelationLoadService.buildRelationRespVos(List.of(relation), orgId));
        // 编号缺失（目标对象已被删）时依次回退标题、对象id，保证留痕可定位
        String target = respVo != null
                ? StringUtils.defaultIfBlank(respVo.getRelationCode(), respVo.getRelationTitle())
                : null;
        return relationOperateTypeName(relation.getRelationType()) + "-" + (bind ? "绑定关联" : "解除关联") + "-"
                + StringUtils.defaultIfBlank(target, String.valueOf(relation.getRelationId()));
    }

    /**
     * 关联类型操作留痕展示名（关联任务/关联计划/关联会议，对齐详情页关联页签命名；未匹配回退枚举描述）
     *
     * @param relationType 关联类型值
     * @return 展示名
     */
    private String relationOperateTypeName(Integer relationType) {
        HrTalkRelationTypeEnum typeEnum = HrTalkRelationTypeEnum.getByVal(relationType);
        if (typeEnum == HrTalkRelationTypeEnum.TASK) {
            return "关联任务";
        }
        if (typeEnum == HrTalkRelationTypeEnum.PLAN) {
            return "关联计划";
        }
        if (typeEnum == HrTalkRelationTypeEnum.CONFERENCE) {
            return "关联会议";
        }
        return typeEnum != null ? typeEnum.getDesc() : "";
    }

    /**
     * 校验关联类型合法（仅支持 1 工作任务 2 工作计划 3 会议记录）
     *
     * @param relationType 关联类型
     */
    private void validateRelationType(Integer relationType) {
        HrTalkRelationTypeEnum typeEnum = HrTalkRelationTypeEnum.getByVal(relationType);
        if (typeEnum == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_RELATION_TYPE_ERROR);
        }
    }

    /**
     * 组装关联对象实体（绑定入参 → 子表实体，组织取任务组织）
     *
     * @param task  面谈任务
     * @param reqVo 绑定入参
     * @return 关联对象实体
     */
    private HrTalkRelation buildRelation(HrTalkTask task, HrTalkRelationActionReqVo reqVo) {
        HrTalkRelation relation = new HrTalkRelation();
        relation.setTalkId(task.getId());
        relation.setRelationType(reqVo.getRelationType());
        relation.setRelationId(reqVo.getRelationId());
        relation.setOrgId(task.getOrgId());
        return relation;
    }

    /**
     * 追加一行"字段名：前值 → 后值"（空值展示"—"）
     */
    private void appendDiff(List<String> lines, String field, String before, String after) {
        if (StringUtils.equals(StringUtils.defaultString(before), StringUtils.defaultString(after))) {
            return;
        }
        lines.add(field + "：" + StringUtils.defaultIfBlank(before, "—") + " → " + StringUtils.defaultIfBlank(after, "—"));
    }

    /**
     * 场景枚举名
     */
    private String sceneName(Integer scene) {
        HrTalkSceneEnum sceneEnum = HrTalkSceneEnum.getByVal(scene);
        return sceneEnum != null ? sceneEnum.getDesc() : null;
    }

    /**
     * 时间格式化（diff 展示）
     */
    private String formatTime(Date time) {
        return time != null ? DateUtil.format(time, DIFF_TIME_PATTERN) : null;
    }

    /**
     * 高风险/需签字 0/1 转否/是
     */
    private String yesNo(Integer val) {
        return Integer.valueOf(1).equals(val) ? "是" : "否";
    }

    /**
     * 记录状态流转操作（含取消/驳回原因；同步写动态时间线，同会议 CONFERENCE_STATE_CHANGE 口径）
     */
    private void recordStatusChange(HrTalkTask task, HrTalkStatusEnum from, HrTalkStatusEnum to, String reason) {
        String fromName = from != null ? from.getDesc() : null;
        String detail = "面谈状态：" + StringUtils.defaultString(fromName) + " → " + to.getDesc();
        hrTalkOperateRecordService.record(task, HrTalkOperateTypeEnum.UPDATE, detail, reason);
        hrTalkCommentService.insertDynamic(task.getId(), buildStatusChangeDynamic(task, from, to),
                SecurityUtil.getSimpleUser());
    }

    /**
     * 记录状态流转操作（无原因）
     */
    private void recordStatusChange(HrTalkTask task, HrTalkStatusEnum from, HrTalkStatusEnum to) {
        recordStatusChange(task, from, to, null);
    }

    /**
     * 记录普通操作明细
     */
    private void recordOperate(HrTalkTask task, String detail) {
        hrTalkOperateRecordService.record(task, HrTalkOperateTypeEnum.UPDATE, detail, null);
    }

    /**
     * 组装状态流转动态内容："{操作人}将面谈从{前状态}更改为{后状态}"
     *
     * @param task 面谈任务（状态已按 CAS 更新，操作人取当前登录人快照）
     * @param from 流转前状态
     * @param to   流转后状态
     * @return 动态文本
     */
    private String buildStatusChangeDynamic(HrTalkTask task, HrTalkStatusEnum from, HrTalkStatusEnum to) {
        String operator = SecurityUtil.getSimpleUser().getRealName();
        String fromName = from != null ? from.getDesc() : "";
        return operator + "将面谈从" + fromName + "更改为" + to.getDesc();
    }

    /**
     * 校验开始面谈、完成面谈及签字确认提交共用的计划时间与地点。
     */
    private void validatePlanAndPlace(HrTalkTask task) {
        validatePlanTime(task.getPlanStartTime(), task.getPlanEndTime());
        if (StringUtils.isBlank(task.getPlace())) {
            throw new ServiceException(HrErrorCode.HR_TALK_PLACE_REQUIRED);
        }
    }

    /**
     * 校验状态流转的前置状态与编辑资格，包含创建人的直属/分属上级链。
     */
    private void checkStatusAndPermission(HrTalkTask task, SimpleUserInfo simpleUser,
                                          ErrorCodeModel errorCode, HrTalkStatusEnum... allowedStatuses) {
        boolean statusOk = false;
        for (HrTalkStatusEnum allowed : allowedStatuses) {
            if (allowed.getVal().equals(task.getStatus())) {
                statusOk = true;
                break;
            }
        }
        if (!statusOk) {
            throw new ServiceException(errorCode);
        }
        checkEditPermission(task, simpleUser, HrErrorCode.HR_TALK_NO_OPERATE_PERMISSION);
    }

    /**
     * 校验编辑及关联项维护的状态与编辑资格，参与人兼任上级时按较高权限处理。
     *
     * @param task 当前面谈任务
     * @param simpleUser 当前用户
     * @throws ServiceException 状态不允许或无编辑权限时抛出
     */
    private void checkEditStatusAndPermission(HrTalkTask task, SimpleUserInfo simpleUser) {
        if (!HrTalkStatusEnum.WAIT_TALK.getVal().equals(task.getStatus())
                && !HrTalkStatusEnum.TALKING.getVal().equals(task.getStatus())) {
            throw new ServiceException(HrErrorCode.HR_TALK_UPDATE_STATUS_ERROR);
        }
        checkEditPermission(task, simpleUser, HrErrorCode.HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED);
    }

    /**
     * 编辑与状态流转共用身份校验，不授予上级代签资格。
     */
    private void checkEditPermission(HrTalkTask task, SimpleUserInfo simpleUser, ErrorCodeModel permissionErrorCode) {
        boolean permitted = permissionQueryService.hasOperatePermission(
                task.getInterviewerId(), task.getCreateBy(), simpleUser.getOrgId(), simpleUser.getUserId())
                || permissionQueryService.hasCreatorSuperiorEditPermission(task.getCreateBy(),
                permissionQueryService.listEditSubordinateUserIds(simpleUser.getOrgId(), simpleUser.getUserId()));
        if (!permitted) {
            throw new ServiceException(permissionErrorCode);
        }
    }

    /**
     * 删除身份校验（主谈人及其直属/分属上级链 ∪ 创建人及其直属/分属上级链 ∪ 组织总经理；
     * 创建人上级资格复用循环外加载的下属账号集合；
     * 2026-10-27 权限取大：参与人只读不再拦截有操作权限的用户——主谈人链/创建人/总经理兼任参与人时
     * 按操作权限放行；无操作权限者（含纯参与人）一律拒绝，错误提示同码）
     *
     * @param task 当前面谈任务
     * @param simpleUser 当前用户
     * @param permissionErrorCode 无权限时的错误码
     * @param editSubordinateUserIds 当前用户的下属账号集合
     */
    private void checkOperatePermission(HrTalkTask task, SimpleUserInfo simpleUser,
                                        ErrorCodeModel permissionErrorCode, Set<Long> editSubordinateUserIds) {
        boolean permitted = permissionQueryService.hasOperatePermission(
                task.getInterviewerId(), task.getCreateBy(), simpleUser.getOrgId(), simpleUser.getUserId())
                || permissionQueryService.hasCreatorSuperiorEditPermission(task.getCreateBy(), editSubordinateUserIds);
        if (!permitted) {
            throw new ServiceException(permissionErrorCode);
        }
    }

    /**
     * 校验登录用户是否具备对应的菜单按钮权限。
     */
    private void checkButtonPermission(String permission, ErrorCodeModel errorCode) {
        HrTalkPermissionUtil.check(permission, errorCode);
    }

    /**
     * 校验任务存在
     */
    private HrTalkTask requireExists(Long id) {
        HrTalkTask task = this.getById(id);
        if (task == null) {
            throw new ServiceException(HrErrorCode.HR_TALK_NOT_EXISTS);
        }
        return task;
    }

    /**
     * CAS 状态流转（前置状态不匹配视为并发冲突；实际起止时间随流转写入，4d）
     */
    private void casUpdateStatus(HrTalkTask task, HrTalkStatusEnum toStatus,
                                 Date actualStartTime, Date actualEndTime) {
        Integer rows = hrTalkTaskMapper.casUpdateStatus(task.getId(), task.getStatus(), toStatus.getVal(),
                actualStartTime, actualEndTime);
        if (rows == null || rows == 0) {
            throw new ServiceException(HrErrorCode.DATA_CHANGED);
        }
    }

    /**
     * 保存子表（旁听人，按账号去重保留首个防唯一索引冲突；关联项改为绑定/解绑接口即时维护，不随保存提交）
     */
    private void saveChildren(Long talkId, HrTalkTaskUpsertVo reqVo) {
        if (CollUtil.isNotEmpty(reqVo.getAttendees())) {
            Set<Long> seenUserIds = new HashSet<>();
            List<HrTalkAttendee> attendees = reqVo.getAttendees().stream()
                    .filter(vo -> vo != null && seenUserIds.add(vo.getUserId()))
                    .map(vo -> {
                        HrTalkAttendee attendee = new HrTalkAttendee();
                        attendee.setTalkId(talkId);
                        attendee.setUserId(vo.getUserId());
                        attendee.setUserName(vo.getUserName());
                        attendee.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
                        return attendee;
                    }).collect(Collectors.toList());
            hrTalkAttendeeMapper.insert(attendees);
        }
    }

    /**
     * 重写参与人子表（编辑场景：先删旧行再插新行；关联项由绑定/解绑接口维护，此处不再重写）
     */
    private void rewriteAttendees(Long talkId, HrTalkTaskUpsertVo reqVo) {
        // 逻辑删除的旧行仍占用子表唯一索引，重写前必须物理删除。
        hrTalkTaskMapper.physicalDeleteAttendees(List.of(talkId));
        saveChildren(talkId, reqVo);
    }

    /**
     * 写签字记录（签字动作带签章快照，B10）
     */
    private void saveSignRecord(HrTalkTask task, SimpleUserInfo simpleUser,
                                HrTalkSignRoleEnum role, HrTalkSignActionEnum action,
                                String rejectReason, String sealUrl) {
        HrTalkSignRecord record = new HrTalkSignRecord();
        record.setTalkId(task.getId());
        record.setSignUserId(simpleUser.getUserId());
        record.setSignUserName(simpleUser.getRealName());
        record.setSignRole(role.getVal());
        record.setActionType(action.getVal());
        record.setRejectReason(rejectReason);
        record.setSealUrl(sealUrl);
        record.setSignTime(new Date());
        record.setOrgId(task.getOrgId());
        hrTalkSignRecordMapper.insert(record);
    }

    /**
     * 推送面谈消息（人工触发场景用 sync 版；失败仅记录日志不回滚业务，照会议范式）
     */
    private void pushMessage(MessageKeyEnum key, HrTalkTask task, List<Long> toIds, SimpleUserInfo simpleUser) {
        pushMessage(key, task, toIds, simpleUser, task.getCode());
    }

    /**
     * 推送面谈消息（bodyParams 为模板占位参数，缺省仅面谈编号；失败仅告警不回滚，消息失败不影响业务事务）
     *
     * @param key        消息模板 key
     * @param task       面谈任务（取编号与跳转参数）
     * @param toIds      接收人账号id集合
     * @param simpleUser 操作人快照（租户/组织）
     * @param bodyParams 模板占位参数（如驳回消息为 编号+驳回原因 两个占位）
     */
    private void pushMessage(MessageKeyEnum key, HrTalkTask task, List<Long> toIds, SimpleUserInfo simpleUser,
                             Object... bodyParams) {
        try {
            MessagePushParam pushParam = new MessagePushParam(toIds, simpleUser.getTenantId(), simpleUser.getOrgId());
            Object[] params = bodyParams != null && bodyParams.length > 0 ? bodyParams : new Object[]{task.getCode()};
            pushParam.setBodyParam(new MessageBodyParam(params));
            pushParam.addMessageJump(task.getId(), BizSourceBillTypeEnum.HR_TALK, task.getCode(), null);
            MessagePushUtil.syncPushMessage(key, pushParam);
        } catch (Exception e) {
            log.warn("面谈消息推送失败, key={}, talkId={}", key.getMsgKey(), task.getId(), e);
        }
    }
}
