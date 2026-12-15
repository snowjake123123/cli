package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttPunchTriggerTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.util.attendance.HrAttWifiUtil;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchWriteContext;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchPreJudgeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchSubmitReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchPreJudgeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchSubmitRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * APP 打卡事务写入服务。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttPunchWriteService {

    @Resource
    private HrAttDayNodeMapper hrAttDayNodeMapper;

    @Resource
    private HrAttPunchEventMapper hrAttPunchEventMapper;

    @Resource
    private HrAttAttendanceContextService hrAttAttendanceContextService;

    @Resource
    private HrAttFieldApprovalService hrAttFieldApprovalService;

    @Resource
    private HrAttPunchUpdateService punchUpdateService;

    @Resource
    private HrAttPunchValidateService hrAttPunchValidateService;

    @Resource
    private HrAttDayCalcService hrAttDayCalcService;
    @Resource
    private HrAttDayConfigService hrAttDayConfigService;

    @Resource
    private SysFileService sysFileService;

    /**
     * 在员工业务日锁内预判手动首次或更新打卡，不写入任何业务数据。
     *
     * @param reqVo 所选节点、页面版本与操作类型
     * @param user  当前用户
     * @return 此刻打卡的预期节点结果
     */
    public HrAttPunchPreJudgeRespVo preJudge(HrAttPunchPreJudgeReqVo reqVo, SimpleUserInfo user) {
        // 1. 请求身份字段只用于校验，不接受客户端指定人员、业务日期或打卡时间。
        if (reqVo == null || !JHLongUtil.isNotNullOrZero(reqVo.getNodeId()) || reqVo.getNodeId() < 0
                || !JHLongUtil.isNotNullOrZero(reqVo.getGroupVersionId()) || reqVo.getGroupVersionId() < 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        if (!Integer.valueOf(1).equals(reqVo.getOperateType()) && !Integer.valueOf(2).equals(reqVo.getOperateType())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_OPERATE_TYPE_INVALID);
        }
        HrAttDayNode selected = hrAttDayNodeMapper.selectOne(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getId, reqVo.getNodeId()).eq(HrAttDayNode::getOrgId, user.getOrgId())
                .eq(HrAttDayNode::getUserId, user.getUserId()));
        if (selected == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NODE_INVALID);
        }
        // 2. 使用已有两锁及事务保护一次预判读取，结束即释放，不把锁延续到用户确认。
        log.debug("获取打卡预判业务日锁，userId={}, nodeId={}", user.getUserId(), reqVo.getNodeId());
        List<String> locks = HrAttDayChangeLocks.acquire(user.getTenantId(), user.getOrgId(),
                user.getUserId(), selected.getAttendanceDate());
        try {
            return SpringUtil.getBean(HrAttPunchWriteService.class)
                    .doPreJudge(BeanUtil.copyProperties(reqVo, HrAttPunchSubmitReqVo.class), user);
        } finally {
            HrAttDayChangeLocks.release(locks);
            log.debug("释放打卡预判业务日锁，userId={}, nodeId={}", user.getUserId(), reqVo.getNodeId());
        }
    }

    /**
     * 复用真实打卡校验后，在内存模拟事实；事务只保护读取一致性，不落账或刷新结果缓存。
     *
     * @param reqVo 仅携带节点、版本与手动操作类型的请求
     * @param user  当前用户
     * @return 预期节点结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public HrAttPunchPreJudgeRespVo doPreJudge(HrAttPunchSubmitReqVo reqVo, SimpleUserInfo user) {
        log.debug("预判考勤打卡，userId={}, nodeId={}, operateType={}",
                user.getUserId(), reqVo.getNodeId(), reqVo.getOperateType());
        // 1. 快照、归属、节点生成代与正式写入使用同一条校验链。
        HrAttPunchWriteContext context = loadContext(reqVo, user);
        Date now = new Date();
        validateResultOperation(reqVo, context, user, now);
        // 2. 不校验设备、地点或照片，不失效旧事实、不提交新事实。
        HrAttPunchPreJudgeRespVo response = hrAttDayCalcService.previewNodeResult(user, context.getDayContext(),
                context.getNode(), now, context.getOldEvent());
        log.debug("预判考勤打卡完成，nodeId={}, nodeResult={}", reqVo.getNodeId(), response.getNodeResult());
        return response;
    }

    /**
     * 在分布式锁内完成一次打卡事务。
     *
     * <p>本方法只负责并发互斥，不带事务；实际写入由 {@link #doWrite} 在事务中完成。
     * 锁由本服务持有，任何调用方都自动获得并发保护。</p>
     *
     * @param reqVo 打卡请求
     * @param user  当前用户
     * @param timings 本次提交的分段计时
     * @return 打卡结果
     */
    public HrAttPunchSubmitRespVo write(HrAttPunchSubmitReqVo reqVo, SimpleUserInfo user, StopWatch timings) {
        timings.start("nodeLookup");
        HrAttDayNode selected = hrAttDayNodeMapper.selectOne(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getId, reqVo.getNodeId()).eq(HrAttDayNode::getOrgId, user.getOrgId())
                .eq(HrAttDayNode::getUserId, user.getUserId()));
        if (selected == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NODE_INVALID);
        }
        timings.stop();
        timings.start("dayLock");
        List<String> locks = HrAttDayChangeLocks.acquire(user.getTenantId(), user.getOrgId(),
                user.getUserId(), selected.getAttendanceDate());
        try {
            timings.stop();
            // 经 Spring 代理开启事务，提交完成后才释放业务日锁。
            log.info("写入考勤打卡，userId={}, nodeId={}", user.getUserId(), reqVo.getNodeId());
            timings.start("context");
            HrAttPunchSubmitRespVo response = SpringUtil.getBean(HrAttPunchWriteService.class).doWrite(reqVo, user, timings);
            timings.stop();
            log.info("考勤打卡完成，userId={}, eventId={}", user.getUserId(), response.getEventId());
            return response;
        } finally {
            if (timings.isRunning()) {
                timings.stop();
            }
            timings.start("unlock");
            HrAttDayChangeLocks.release(locks);
            timings.stop();
        }
    }

    /**
     * 打卡写入事务：装配上下文 → 四段守卫 → 写入收尾。
     *
     * <p>守卫阶段任一环节不通过均直接抛业务异常，不存在「校验通过但不写入」的中间态。</p>
     *
     * @param reqVo 打卡请求
     * @param user  当前用户
     * @param timings 本次提交的分段计时
     * @return 打卡结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public HrAttPunchSubmitRespVo doWrite(HrAttPunchSubmitReqVo reqVo, SimpleUserInfo user, StopWatch timings) {
        // ① 上下文：一次查齐节点、归属、考勤组与班次
        HrAttPunchWriteContext context = loadContext(reqVo, user);
        timings.stop();
        // ②③④⑤ 守卫：任一环节不通过即抛业务异常
        Date punchTime = guard(reqVo, context, user, timings);
        // ⑥ 写入与收尾
        HrAttPunchSubmitRespVo response = persist(context, reqVo, user, punchTime, timings);
        timings.start("commit");
        return response;
    }

    /**
     * 装配写入上下文并校验节点归属、考勤组与是否仍需打卡。
     *
     * @param reqVo 打卡请求
     * @param user  当前用户
     * @return 写入上下文
     */
    private HrAttPunchWriteContext loadContext(HrAttPunchSubmitReqVo reqVo, SimpleUserInfo user) {
        // 按节点ID加载并校验归属，防止跨用户/跨组织越权打卡
        HrAttDayNode node = hrAttDayNodeMapper.selectOne(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getId, reqVo.getNodeId())
                .eq(HrAttDayNode::getOrgId, user.getOrgId())
                .eq(HrAttDayNode::getUserId, user.getUserId())
                .last("LIMIT 1"));
        if (node == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NODE_INVALID);
        }
        // 重放归属，组变更或未归组视为上下文已变化
        HrAttPunchDayContext dayContext = hrAttDayConfigService.load(user.getOrgId(), user.getUserId(),
                node.getAttendanceDate(), true);
        HrAttScopeOwnerVo owner = dayContext.getOwner();
        if (owner.getGroupId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_GROUP_CHANGED);
        }
        // 装配内核上下文，校验当日是否仍需打卡、组是否仍存在
        if (!JHLongUtil.isNotNullOrZero(reqVo.getGroupVersionId())
                || !Objects.equals(reqVo.getGroupVersionId(), dayContext.getGroupVersionId())
                || !Objects.equals(node.getGroupVersionId(), dayContext.getGroupVersionId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        if (!Boolean.TRUE.equals(owner.getNeedPunch()) || dayContext.getGroup() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED);
        }
        HrAttPunchWriteContext context = new HrAttPunchWriteContext();
        context.setNode(hrAttDayCalcService.currentPunchNode(user, dayContext, node));
        context.setOwner(owner);
        context.setDayContext(dayContext);
        context.setDayResult(dayContext.getDayResult());
        return context;
    }

    /**
     * 执行四段守卫校验，任一环节不通过直接抛业务异常。
     *
     * @param reqVo   打卡请求
     * @param context 写入上下文
     * @param user    当前用户
     * @param timings 本次提交的分段计时
     * @return 最后一次校验所用的打卡时间
     */
    private Date guard(HrAttPunchSubmitReqVo reqVo, HrAttPunchWriteContext context, SimpleUserInfo user,
                       StopWatch timings) {
        timings.start("resultValidation");
        Date punchTime = new Date();
        validateResultOperation(reqVo, context, user, punchTime);
        timings.stop();
        // ⑤ 现场校验只在真实提交时执行，预判不代表设备或地点已经通过。
        timings.start("onSiteValidation");
        validateOnSite(reqVo, context);
        punchTime = new Date();
        if (Integer.valueOf(2).equals(reqVo.getOperateType())) {
            // 现场校验可能跨过允许更新的最后一分钟，落库时间与复核时间保持一致。
            requireUpdateAllowed(context, punchTime);
        }
        timings.stop();
        return punchTime;
    }

    /**
     * 预判和真实提交共用操作、窗口、来源及旧事实校验，防止更新打卡口径分叉。
     *
     * @param reqVo   本次操作请求
     * @param context 权威业务日及节点
     * @param user    当前用户
     * @param now     本次校验的服务端时间
     */
    private void validateResultOperation(HrAttPunchSubmitReqVo reqVo, HrAttPunchWriteContext context,
                                         SimpleUserInfo user, Date now) {
        // ② 操作与窗口（含自动打卡正常迟到窗口）
        validateOperation(reqVo, context, now);
        // ③ 日结果护栏
        validateDayResult(context);
        // ④ 旧事实分支
        HrAttDayNode node = context.getNode();
        context.setOldEvent(currentEvent(node, user));
        context.setPendingFieldEvents(punchUpdateService.pendingEvents(user, List.of(node))
                .getOrDefault(node.getId(), List.of()));
        if (Integer.valueOf(2).equals(reqVo.getOperateType())) {
            requireUpdateAllowed(context, now);
        } else if (context.getOldEvent() != null || !context.getPendingFieldEvents().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NODE_COMPLETED);
        }
    }

    /**
     * 校验日结果：外部来源不可由原生打卡覆盖，待重算或组变更时阻止写入。
     *
     * @param context 写入上下文
     */
    private void validateDayResult(HrAttPunchWriteContext context) {
        HrAttDayResult dayResult = context.getDayResult();
        if (dayResult == null) {
            return;
        }
        if (!HrAttSourceEnum.NATIVE.getCode().equals(dayResult.getSource())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_EXTERNAL_RESULT);
        }
        if (!Objects.equals(dayResult.getGroupVersionId(), context.getDayContext().getGroupVersionId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_GROUP_CHANGED);
        }
    }

    /**
     * 在预判和正式写入时执行相同的更新资格校验。
     *
     * @param context 写入上下文
     * @param now     校验时刻
     */
    private void requireUpdateAllowed(HrAttPunchWriteContext context, Date now) {
        HrAttDayNode node = context.getNode();
        ErrorCodeModel error = HrAttPunchUpdateService.updateError(node, node.getWindowStart(),
                context.getOldEvent(), context.getPendingFieldEvents(), now);
        if (error != null) {
            throw new ServiceException(error);
        }
    }

    /**
     * 校验设备绑定与打卡方式。
     *
     * <p>设备风险按 PRD 3.4「疑似作弊只记录和提示，不阻断本期打卡」处理，
     * 风险判定与记录整体移至打卡后置处理，事务内不评估也不拦截。</p>
     *
     * @param reqVo   打卡请求
     * @param context 写入上下文
     */
    private void validateOnSite(HrAttPunchSubmitReqVo reqVo, HrAttPunchWriteContext context) {
        Long orgId = context.getDayContext().getGroup().getOrgId();
        Long userId = context.getOwner().getUserId();
        context.setLocationName(hrAttPunchValidateService.validateMethod(
                hrAttAttendanceContextService.loadPunchGroup(context.getDayContext().getGroup(), orgId),
                reqVo, orgId, context));
        if (Integer.valueOf(3).equals(reqVo.getOperateType())) {
            // 自动打卡须已绑定该设备且已开启设备自动开关
            hrAttPunchValidateService.requireAutoEnabled(orgId, userId, reqVo.getDeviceId());
        }
    }

    /**
     * 写入打卡事实并完成收尾：作废旧事实、插入新事实、关联照片、按需发起外勤审批、重算结果。
     *
     * @param context   写入上下文
     * @param reqVo     打卡请求
     * @param user      当前用户
     * @param punchTime 通过窗口校验的打卡时间
     * @param timings 本次提交的分段计时
     * @return 打卡结果
     */
    private HrAttPunchSubmitRespVo persist(HrAttPunchWriteContext context, HrAttPunchSubmitReqVo reqVo,
                                           SimpleUserInfo user, Date punchTime, StopWatch timings) {
        timings.start("persistFact");
        HrAttPunchEvent oldEvent = context.getOldEvent();
        // 由归属映射员工快照，无档案或无姓名不允许写入事实
        HrAttActiveUserVo employee = HrAttAttendanceContextService.toEmployee(context.getOwner());
        if (employee == null || employee.getEmployeeName() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        HrAttPunchEvent event = buildEvent(context, reqVo, user, employee, punchTime);
        boolean needsApproval = Integer.valueOf(0).equals(event.getCountResultFlag());
        for (HrAttPunchEvent pending : context.getPendingFieldEvents()) {
            hrAttFieldApprovalService.cancelPendingApproval(pending);
            punchUpdateService.invalidateReplacedEvent(pending.getId(), 0, user.getUserId(), punchTime);
        }
        if (oldEvent != null && !needsApproval) {
            punchUpdateService.invalidateReplacedEvent(oldEvent.getId(), 1, user.getUserId(), punchTime);
        }
        if (hrAttPunchEventMapper.insert(event) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        // 照片是打卡证据的一部分，必须在发起外勤审批前与同事务关联，关联失败整笔回滚
        relatePhotos(reqVo, event.getId());
        timings.stop();
        // 外勤需审批：在同一事务内发起独立审批，流程不可用时整体回滚，不留「有事实无流程」脏数据
        if (needsApproval) {
            timings.start("fieldApproval");
            hrAttFieldApprovalService.startApproval(event, oldEvent == null ? null : oldEvent.getId());
            timings.stop();
        }
        // 设备绑定与风险记录由 AppService 在事务提交后异步执行
        timings.start("nodeAndDayResult");
        HrAttPunchSubmitRespVo response = buildResponse(context, event, user);
        timings.stop();
        return response;
    }

    /**
     * 将本次提交的照片关联到当前打卡事实，沿用打卡事务并在失败时阻止后续审批。
     *
     * @param reqVo   打卡请求
     * @param eventId 新打卡事实ID
     */
    private void relatePhotos(HrAttPunchSubmitReqVo reqVo, Long eventId) {
        BizFileReq fileReq = reqVo.getFileReq();
        if (fileReq == null || fileReq.getAddFileList() == null || fileReq.getAddFileList().isEmpty()) {
            return;
        }
        // 打卡照片业务类型由服务端固定，客户端仅提交文件关系变更
        fileReq.setObjType(FileObjTypeEnum.HR_ATT_PUNCH_PHOTO.getObjType());
        sysFileService.updateFileRelated(fileReq, eventId);
    }

    /**
     * 组装打卡事实字段。
     *
     * @param context  写入上下文
     * @param reqVo    打卡请求
     * @param user     当前用户
     * @param employee 员工快照
     * @param now      打卡时间
     * @return 打卡事实
     */
    private HrAttPunchEvent buildEvent(HrAttPunchWriteContext context, HrAttPunchSubmitReqVo reqVo,
                                       SimpleUserInfo user, HrAttActiveUserVo employee, Date now) {
        HrAttDayNode node = context.getNode();
        HrAttPunchEvent event = new HrAttPunchEvent();
        // 身份与组织：写入时快照，事后改名不影响历史记录
        event.setUserId(user.getUserId());
        event.setEmployeeId(employee.getEmployeeId());
        event.setEmployeeNo(employee.getEmployeeNo());
        event.setEmployeeName(employee.getEmployeeName());
        event.setDeptId(employee.getDeptId());
        event.setDeptName(employee.getDeptName());
        event.setOrgId(user.getOrgId());
        event.setTenantId(user.getTenantId());
        event.setGroupId(context.getDayContext().getGroup().getId());
        // 打卡事实
        event.setAttendanceDate(node.getAttendanceDate());
        event.setEventType(node.getNodeDirection());
        event.setEventTime(now);
        event.setTargetScheduledTime(node.getScheduledTime());
        event.setTargetNodeScene(node.getNodeScene());
        if (HrAttDayNodeComposer.isUnscheduledOvertime(node)) {
            event.setTargetNodeId(node.getId());
        }
        // 方式与触发
        event.setMethod(context.getMethod());
        event.setTriggerType(Integer.valueOf(3).equals(reqVo.getOperateType())
                ? HrAttPunchTriggerTypeEnum.AUTO.getCode() : HrAttPunchTriggerTypeEnum.MANUAL.getCode());
        // 更新属性属于事实，申请重算迁移到其他节点后仍保留本次操作来源。
        event.setUpdatedFlag(Integer.valueOf(2).equals(reqVo.getOperateType()) ? 1 : 0);
        event.setFieldFlag(zero(reqVo.getFieldFlag()));
        // 外勤需审批时先置「审批中」且不参与结果计算，审批通过后由回调置为有效并定点重算；
        // 无需审批的外勤与普通打卡一致，直接有效
        boolean fieldNeedApproval = Integer.valueOf(1).equals(reqVo.getFieldFlag())
                && Integer.valueOf(1).equals(context.getDayContext().getGroup().getFieldApprovalFlag());
        if (fieldNeedApproval) {
            event.setTargetNodeId(node.getId());
        }
        // 现场信息
        event.setDeviceId(reqVo.getDeviceId());
        event.setLocationName(context.getLocationName());
        event.setLongitude(decimal(reqVo.getLongitude()));
        event.setLatitude(decimal(reqVo.getLatitude()));
        event.setLocationAccuracy(decimal(reqVo.getLocationAccuracy()));
        event.setWifiBssid(normalizeBssid(reqVo.getWifiBssid()));
        // 保留有效设备上报名称快照；系统未知占位名称不作为事实保存。
        event.setWifiSsid(HrAttWifiUtil.isValidSsid(reqVo.getWifiSsid()) ? reqVo.getWifiSsid() : null);
        event.setRemark(reqVo.getRemark());
        // 标记位
        event.setValidStatus(1);
        event.setCountResultFlag(fieldNeedApproval ? 0 : 1);
        event.setSource(HrAttSourceEnum.NATIVE.getCode());
        event.setCreateBy(user.getUserId());
        event.setCreateTime(now);
        event.setUpdateBy(user.getUserId());
        event.setUpdateTime(now);
        return event;
    }

    /**
     * 定点更新目标节点并组装响应。
     *
     * <p>复用本事务锁内配置，事实与节点重新读取；同步更新受影响节点与人员日投影，不重建计划。</p>
     *
     * @param context 写入上下文
     * @param event   已落库的打卡事实
     * @param user    当前用户
     * @return 打卡结果
     */
    private HrAttPunchSubmitRespVo buildResponse(HrAttPunchWriteContext context, HrAttPunchEvent event,
                                                 SimpleUserInfo user) {
        HrAttDayNode node = context.getNode();
        // 待审批事实不改节点和日结果；若流程已同步通过，则直接读取回调写好的本次结果。
        HrAttDayNode hitNode = Integer.valueOf(0).equals(event.getCountResultFlag())
                ? hrAttDayNodeMapper.selectOne(new LambdaQueryWrapper<HrAttDayNode>()
                        .eq(HrAttDayNode::getId, node.getId()).eq(HrAttDayNode::getEvidenceId, event.getId()))
                : hrAttDayCalcService.updateAfterPunchInTx(user, context.getDayContext(), event);
        HrAttPunchSubmitRespVo response = new HrAttPunchSubmitRespVo();
        response.setPunchedFlag(1);
        response.setEventId(event.getId());
        response.setEventTime(event.getEventTime());
        response.setNodeResult(hitNode == null ? null : hitNode.getNodeResult());
        response.setAttendanceDate(node.getAttendanceDate());
        return response;
    }

    /**
     * 校验操作类型和当前开放窗口，自动打卡额外要求预判为正常。
     *
     * @param reqVo   操作请求
     * @param context 权威业务日及目标节点
     * @param now     本次校验时刻
     */
    private void validateOperation(HrAttPunchSubmitReqVo reqVo, HrAttPunchWriteContext context, Date now) {
        HrAttDayNode node = context.getNode();
        if (!HrAttPunchFactMatcher.requiresPunch(node)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED);
        }
        // 操作类型仅允许 1首次 2更新 3自动
        if (reqVo.getOperateType() == null || reqVo.getOperateType() < 1 || reqVo.getOperateType() > 3) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_OPERATE_TYPE_INVALID);
        }
        // 更新窗口由共用资格方法校验，优先返回上班卡的具体拒绝原因。
        if (!Integer.valueOf(2).equals(reqVo.getOperateType())
                && !HrAttPunchUpdateService.inWindow(node, node.getWindowStart(), now)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_WINDOW_CLOSED);
        }
        // 自动打卡额外校验「正常迟到窗口」（规则口径更严于通用窗口）
        if (Integer.valueOf(3).equals(reqVo.getOperateType())
                && !autoWithinNormalWindow(node, context.getDayContext(), context.getDayContext().getGroup().getOrgId(), now)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_WINDOW_CLOSED);
        }
    }

    private boolean autoWithinNormalWindow(HrAttDayNode node, HrAttPunchDayContext context,
                                           Long orgId, Date now) {
        if (Integer.valueOf(2).equals(node.getNodeScene())) {
            Date trigger = HrAttDayNodeComposer.isUnscheduledOvertime(node)
                    ? hrAttDayCalcService.overtimeAutoTriggerTime(context, node, orgId) : node.getScheduledTime();
            return trigger != null && !now.before(trigger);
        }
        if (Integer.valueOf(2).equals(node.getNodeDirection()) && now.before(node.getScheduledTime())) {
            return false;
        }
        SimpleUserInfo user = HrAttDayCalcService.buildUser(context.getGroup().getTenantId(),
                orgId, context.getOwner().getUserId());
        return Integer.valueOf(1).equals(hrAttDayCalcService.previewNodeResult(
                user, context, node, now, null).getNodeResult());
    }

    private HrAttPunchEvent currentEvent(HrAttDayNode node, SimpleUserInfo user) {
        if (node.getEvidenceId() == null || (!Integer.valueOf(2).equals(node.getEvidenceType())
                && !Integer.valueOf(3).equals(node.getEvidenceType()))) {
            return null;
        }
        return hrAttPunchEventMapper.selectOne(new LambdaQueryWrapper<HrAttPunchEvent>()
                .eq(HrAttPunchEvent::getId, node.getEvidenceId())
                .eq(HrAttPunchEvent::getOrgId, user.getOrgId())
                .eq(HrAttPunchEvent::getUserId, user.getUserId())
                .eq(HrAttPunchEvent::getValidStatus, 1)
                .eq(HrAttPunchEvent::getCountResultFlag, 1)
                .last("LIMIT 1"));
    }

    private BigDecimal decimal(Double value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private String normalizeBssid(String value) {
        return HrAttWifiUtil.normalizeBssid(value);
    }

    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
