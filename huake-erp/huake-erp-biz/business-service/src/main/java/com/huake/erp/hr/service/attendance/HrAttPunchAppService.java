package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDeviceBind;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttEventTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttPunchPageStatusEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchPageContext;
import com.huake.erp.hr.vo.req.attendance.HrAttAutoDeviceSwitchReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttAutoTriggerReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchPreJudgeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchRecordPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchSubmitReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAutoDeviceSwitchRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPlaceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWifiRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWorkdayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchInitRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchPreJudgeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRecordDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRecordPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRulePlaceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRuleRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRuleRestRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRuleTimeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchSubmitRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchUpdatedEventVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.message.service.MessageInfoService;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.util.StopWatch;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 行政考勤 APP 打卡服务。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Service
@Slf4j
public class HrAttPunchAppService {

    /**
     * 英文用户语言标识。
     */
    private static final String LANG_EN = "en";

    @Resource
    private HrAttScopeResolver hrAttScopeResolver;

    @Resource
    private HrAttAttendanceContextService hrAttAttendanceContextService;

    @Resource
    private HrAttDayCalcService hrAttDayCalcService;

    @Resource
    private HrAttPunchWriteService hrAttPunchWriteService;

    @Resource
    private HrAttPunchUpdateService punchUpdateService;

    @Resource
    private HrAttPunchValidateService hrAttPunchValidateService;

    @Resource
    private HrAttDeviceBindService hrAttDeviceBindService;

    @Resource
    private HrAttGroupService hrAttGroupService;

    @Resource
    private HrAttDayNodeMapper hrAttDayNodeMapper;

    @Resource
    private HrAttPunchEventMapper hrAttPunchEventMapper;

    @Resource
    private HrAttApplyMapper hrAttApplyMapper;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private MessageInfoService messageInfoService;

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 查询当前打卡页面。
     * 主流程：解析归属 → 基础响应与生效申请 → 早退出口 → 页面上下文 → 节点与事实 → 终态 pageStatus。
     *
     * @param deviceId 当前设备ID
     * @return 页面状态
     */
    public BaseResult<HrAttPunchInitRespVo> current(String deviceId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        StopWatch timings = new StopWatch();
        boolean success = false;
        try {
            BaseResult<HrAttPunchInitRespVo> result = current(deviceId, user, timings);
            success = true;
            return result;
        } finally {
            logTimings("打卡首页耗时", user, null, success, timings);
        }
    }

    private BaseResult<HrAttPunchInitRespVo> current(String deviceId, SimpleUserInfo user, StopWatch timings) {
        timings.start("dayConfig");
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        log.debug("读取打卡首页，orgId={}, userId={}", user.getOrgId(), user.getUserId());
        // 1. 当天人员日和配置只装载一次，归属、页面与节点共享同一份权威读取。
        HrAttScopeOwnerVo subject = new HrAttScopeOwnerVo();
        subject.setUserId(user.getUserId());
        HrAttPunchDayContext core = hrAttAttendanceContextService.loadCore(subject, user.getOrgId(), today);
        timings.stop();
        Date now = new Date();
        Map<LocalDate, HrAttPunchDayContext> adjacentContexts = new HashMap<>();
        timings.start("nodes");
        List<HrAttDayNode> nodes = loadPageNodes(user, today, now, core, adjacentContexts);
        timings.stop();
        timings.start("factsAndDefaultNode");
        // 按当日规则判断免卡；休息日/节假日已有加班必打节点时仍展示正常打卡页。
        boolean todayNeedsPunch = Boolean.TRUE.equals(HrAttPunchNeedResolver.resolve(core).getNeedPunch())
                || nodes.stream().anyMatch(node -> HrAttBusinessDate.isSameDay(node.getAttendanceDate(), today)
                        && HrAttPunchFactMatcher.requiresPunch(node));
        Map<Long, HrAttPunchEvent> eventMap = loadEventMap(nodes, user.getOrgId());
        Map<Long, List<HrAttPunchEvent>> pendingEvents = punchUpdateService.pendingEvents(user, nodes);
        Long defaultId = defaultNodeId(nodes, today, now, pendingEvents);
        HrAttDayNode defaultNode = nodes.stream().filter(node -> Objects.equals(node.getId(), defaultId)).findFirst().orElse(null);
        if (defaultNode == null) {
            // 待审批外勤使用更新入口。今日免卡时也保留相邻日可更新的卡。
            defaultNode = nodes.stream()
                    .filter(node -> pendingEvents.containsKey(node.getId())
                            || (!todayNeedsPunch && !HrAttBusinessDate.isSameDay(node.getAttendanceDate(), today)))
                    .filter(node -> isUpdateAllowed(node, nodes, eventMap,
                            pendingEvents.getOrDefault(node.getId(), List.of()), now))
                    .findFirst().orElse(null);
        }
        // 跨日期默认节点的页面配置必须与该节点一致，不能用今日组版本提交次日/昨日的卡。
        HrAttPunchDayContext pageCore = core;
        if (defaultNode != null && !HrAttBusinessDate.isSameDay(defaultNode.getAttendanceDate(), today)) {
            Date date = defaultNode.getAttendanceDate();
            pageCore = adjacentContexts.computeIfAbsent(HrAttBusinessDate.of(date),
                    day -> hrAttAttendanceContextService.loadCore(subject, user.getOrgId(), date));
        }
        timings.stop();
        HrAttScopeOwnerVo owner = pageCore.getOwner();
        // 2. 基础响应 + 统一自动打卡开关
        timings.start("device");
        HrAttPunchInitRespVo response = buildBasePage(owner, user, today, deviceId);
        timings.stop();
        // 申请与是否需卡、是否已建节点无关，所有成功返回分支都要保留。
        timings.start("applications");
        fillApplications(response, user, core);
        timings.stop();
        // 3. 出口：未加入考勤组
        if (owner.getGroupId() == null) {
            return successWithEmptyPage(response, HrAttPunchPageStatusEnum.NO_GROUP);
        }
        // 4. 装配页面上下文（组/班次/地点/Wi-Fi/可用方式/外勤开关）
        timings.start("pageConfig");
        HrAttPunchPageContext page = hrAttAttendanceContextService.loadPage(pageCore, user.getOrgId());
        fillPageConfig(response, page);
        timings.stop();
        timings.start("nodeDisplay");
        // 5. 出口：当日无需打卡
        if (!Boolean.TRUE.equals(owner.getNeedPunch()) || (!todayNeedsPunch && defaultNode == null)) {
            List<HrAttDayNode> displayNodes = nodes.stream()
                    .filter(HrAttDayNodeComposer::isUnscheduledOvertime)
                    .filter(node -> HrAttBusinessDate.isSameDay(node.getAttendanceDate(), today)
                            && Integer.valueOf(1).equals(node.getExemptFlag())).toList();
            if (displayNodes.isEmpty()) {
                return successWithEmptyPage(response, HrAttPunchPageStatusEnum.NO_PUNCH);
            }
            fillNodes(response, user, displayNodes, eventMap, pendingEvents, now);
            response.setPageStatus(HrAttPunchPageStatusEnum.NO_PUNCH.getCode());
            return BaseResult.ofSuccess(response);
        }
        // 6. 节点与打卡事实
        fillNodes(response, user, nodes, eventMap, pendingEvents, now);
        response.setDefaultNodeId(defaultNode == null ? null : defaultNode.getId());
        response.setPageStatus(resolvePageStatus(response));
        return BaseResult.ofSuccess(response);
    }

    /**
     * 预判当前打卡将被判为何种节点结果，供客户端决定是否弹二次确认。
     *
     * <p>首次与更新均复用真实打卡的结果校验和事实匹配，不执行现场校验或持久化。
     * 确认期间时间、申请或配置可能变化，最终结论仍以提交响应为准。</p>
     *
     * @param reqVo 页面节点、组版本ID及本次操作类型
     * @return 预判结果
     */
    public BaseResult<HrAttPunchPreJudgeRespVo> preJudge(HrAttPunchPreJudgeReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return BaseResult.ofSuccess(hrAttPunchWriteService.preJudge(reqVo, simpleUser));
    }

    /**
     * 校验当前设备是否达到当前用户的设备绑定上限。
     *
     * @param deviceId 当前设备标识，可为空
     * @return 达到上限返回 true，否则返回 false
     */
    public BaseResult<Boolean> checkDeviceBindLimit(String deviceId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        boolean limit = hrAttDeviceBindService.isDeviceBindLimit(user.getOrgId(), user.getUserId(), deviceId);
        return BaseResult.ofSuccess(limit);
    }

    /**
     * 判断当前用户的有效考勤组是否允许申请补卡。
     *
     * @return 允许申请返回 true，否则返回 false
     */
    public BaseResult<Boolean> canPatch() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttScopeOwnerVo owner = hrAttScopeResolver.resolveOne(user.getOrgId(), user.getUserId());
        if (owner.getGroupId() == null || !Boolean.TRUE.equals(owner.getNeedPunch())) {
            return BaseResult.ofSuccess(false);
        }
        HrAttGroup group = hrAttAttendanceContextService.loadCore(owner, user.getOrgId(), new Date()).getGroup();
        return BaseResult.ofSuccess(group != null && Objects.equals(group.getOrgId(), user.getOrgId())
                && Integer.valueOf(1).equals(group.getPatchAllowFlag()));
    }

    /**
     * 统一提交首次、更新和自动打卡。
     *
     * @param reqVo 打卡请求
     * @return 打卡结果
     */
    public BaseResult<HrAttPunchSubmitRespVo> punch(HrAttPunchSubmitReqVo reqVo) {
        // 切换账号仅允许查看，禁止代他人提交首次、更新或自动打卡
        if (SecurityUtil.isCheckLoginUser()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 记录本次打卡提交的位置与 Wi-Fi 信息，便于排查定位/Wi-Fi 校验类问题
        log.info("APP打卡提交，userId={}，operateType={}，fieldFlag={}，longitude={}，latitude={}，locationAccuracy={}，locationName={}，wifiSsid={}，wifiBssid={}",
                user.getUserId(), reqVo.getOperateType(), reqVo.getFieldFlag(),
                reqVo.getLongitude(), reqVo.getLatitude(), reqVo.getLocationAccuracy(),
                reqVo.getLocationName(), reqVo.getWifiSsid(), reqVo.getWifiBssid());
        // 并发互斥与事务均由 write 服务内部负责，此处不再重复加锁
        StopWatch timings = new StopWatch();
        boolean success = false;
        try {
            HrAttPunchSubmitRespVo response = hrAttPunchWriteService.write(reqVo, user, timings);
            timings.start("afterCommit");
            Date attendanceDate = response.getAttendanceDate();
            if (attendanceDate != null) {
                // write 事务已提交后再清节点缓存，避免事务未提交时其他请求回填旧节点
                hrAttDayCalcService.evict(user.getTenantId(), user.getOrgId(), user.getUserId(), attendanceDate);
            }
            // 事务已提交，设备风险、绑定和自动通知继续异步执行；照片关系已随打卡事务保存
            submitDeferredWrites(reqVo, response, user);
            success = true;
            return BaseResult.ofSuccess(response);
        } finally {
            logTimings("打卡提交耗时", user, reqVo.getOperateType(), success, timings);
        }
    }

    private void logTimings(String action, SimpleUserInfo user, Integer operateType, boolean success, StopWatch timings) {
        if (timings.isRunning()) {
            timings.stop();
        }
        String stages = Arrays.stream(timings.getTaskInfo())
                .map(task -> task.getTaskName() + "=" + task.getTimeMillis() + "ms")
                .collect(Collectors.joining(","));
        log.info("{}，orgId={}，userId={}，operateType={}，success={}，totalMs={}，stages=[{}]",
                action, user.getOrgId(), user.getUserId(), operateType, success, timings.getTotalTimeMillis(), stages);
    }

    /**
     * 提交打卡后置处理：风险记录、设备绑定和自动打卡通知。
     *
     * <p>照片关系已随打卡事务保存；本方法只处理事务提交后的派生动作，
     * 任一后置处理失败均仅打印日志，不影响打卡结果。</p>
     *
     * <p><b>顺序要求</b>：必须「记录风险」先于「绑定设备」。换机风险依赖打卡前的绑定快照
     * 判断当前设备是否在绑定列表内，若先建立绑定再评估，换机风险会被清空导致漏记。</p>
     *
     * @param reqVo    打卡请求
     * @param response 打卡结果
     * @param user     本次打卡已校验的服务端用户身份
     */
    private void submitDeferredWrites(HrAttPunchSubmitReqVo reqVo, HrAttPunchSubmitRespVo response,
                                      SimpleUserInfo user) {
        try {
            // 提交前复制身份，任务不持有请求上下文或依赖Token；租户与操作人和本次打卡保持一致。
            SimpleUserInfo userSnapshot = BeanUtil.copyProperties(user, SimpleUserInfo.class);
            SecurityUserInfo securitySnapshot = BeanUtil.copyProperties(userSnapshot, SecurityUserInfo.class);
            threadPoolTaskExecutor.execute(() -> runDeferredWrites(reqVo, response, userSnapshot, securitySnapshot));
        } catch (Exception exception) {
            // 线程池拒绝等提交失败仅记日志，不使打卡接口失败
            log.warn("打卡后置处理提交失败，eventId={}", response.getEventId(), exception);
        }
    }

    /**
     * 在本次打卡身份下执行设备风险、绑定与按需通知，并在任务结束后恢复原上下文。
     *
     * @param reqVo    打卡请求
     * @param response 打卡结果
     * @param user     提交时复制的轻量用户身份
     * @param securityUser 从同一身份快照生成的租户与操作人上下文
     */
    private void runDeferredWrites(HrAttPunchSubmitReqVo reqVo, HrAttPunchSubmitRespVo response,
                                    SimpleUserInfo user, SecurityUserInfo securityUser) {
        SecurityUserInfo previousSecurity = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        try {
            // 1. 显式覆盖线程池可能遗留的身份，让租户拦截器和下游服务读取同一打卡用户。
            HuakeSecurityContextHolder.setContext(securityUser);
            SimpleUserContextHolder.setContext(user);
            // 2. 风险记录和设备归属在同一事务完成；自动通知独立处理。
            safeRun("处理设备风险与绑定", response, () -> asyncRecordRisk(reqVo, response));
            if (Integer.valueOf(3).equals(reqVo.getOperateType())) {
                safeRun("推送通知", response, () -> asyncPushNotify(reqVo, response, user));
            }
        } finally {
            // CallerRunsPolicy可能在请求线程执行，不能直接清掉调用线程原有身份。
            if (previousSecurity == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previousSecurity);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
        }
    }

    /**
     * 执行单个后置处理并捕获异常。
     *
     * @param name     步骤名称
     * @param response 打卡结果
     * @param action   后置处理动作
     */
    private void safeRun(String name, HrAttPunchSubmitRespVo response, Runnable action) {
        try {
            action.run();
        } catch (Exception exception) {
            log.warn("打卡后置处理失败：{}，eventId={}", name, response.getEventId(), exception);
        }
    }

    /**
     * 后置处理：评估设备风险并按归属绑定设备。
     *
     * <p>按 PRD 3.4「疑似作弊只记录和提示，不阻断本期打卡」，风险判定整体在此处完成，
     * 事务内不再评估也不拦截。</p>
     *
     * @param reqVo    打卡请求
     * @param response 打卡结果
     */
    private void asyncRecordRisk(HrAttPunchSubmitReqVo reqVo, HrAttPunchSubmitRespVo response) {
        HrAttPunchEvent event = hrAttPunchEventMapper.selectById(response.getEventId());
        if (event == null) {
            return;
        }
        HrAttDayNode node = hrAttDayNodeMapper.selectById(reqVo.getNodeId());
        hrAttPunchValidateService.processDeviceAfterPunch(event, node == null ? null : node.getId(),
                reqVo.getDeviceId(), reqVo.getDeviceSummary());
    }

    /**
     * 后置处理：推送自动打卡成功通知。
     *
     * <p>节点查询与文案组装均在本方法内完成，避免占用请求线程的一次数据库往返。</p>
     *
     * @param reqVo    打卡请求
     * @param response 打卡结果
     * @param user     当前用户
     */
    private void asyncPushNotify(HrAttPunchSubmitReqVo reqVo, HrAttPunchSubmitRespVo response,
                                 SimpleUserInfo user) {
        HrAttDayNode node = hrAttDayNodeMapper.selectById(reqVo.getNodeId());
        if (node == null) {
            return;
        }
        boolean en = LANG_EN.equalsIgnoreCase(user.getLang());
        Object[] content = buildNotifyContent(node.getNodeDirection(), response.getEventTime(), en);
        doPushAutoPunchNotify(user, content, response.getEventId());
    }

    /**
     * 组装通知参数，顺序与模板占位符一致：方向、打卡时间、祝福语。
     *
     * @param direction 节点方向：1上班 2下班
     * @param eventTime 实际打卡时间
     * @param en        是否英文
     * @return 渲染参数
     */
    private Object[] buildNotifyContent(Integer direction, Date eventTime, boolean en) {
        boolean onDuty = !Objects.equals(HrAttEventTypeEnum.OFF_DUTY.getCode(), direction);
        String time = eventTime == null ? "" : DateUtil.format(eventTime, "HH:mm");
        String directionText = onDuty
                ? (en ? "On Duty" : HrAttEventTypeEnum.ON_DUTY.getName())
                : (en ? "Off Duty" : HrAttEventTypeEnum.OFF_DUTY.getName());
        String wishText = onDuty
                ? (en ? "have a good day" : "工作愉快")
                : (en ? "thank you for your hard work today" : "今日辛苦了");
        return new Object[]{directionText, time, wishText};
    }

    /**
     * 线程池内推送通知，异常仅记日志。
     *
     * @param user    当前用户
     * @param content 渲染参数
     * @param eventId 打卡事实ID
     */
    private void doPushAutoPunchNotify(SimpleUserInfo user, Object[] content, Long eventId) {
        try {
            MessageBodyParam bodyParam = new MessageBodyParam();
            bodyParam.setContentParams(content);
            MessagePushParam pushParam = new MessagePushParam();
            pushParam.setToIds(List.of(user.getUserId()));
            pushParam.setTenantId(user.getTenantId());
            pushParam.setOrgId(user.getOrgId());
            pushParam.setBodyParam(bodyParam);
            messageInfoService.pushToApp(MessageKeyEnum.HR_ATT_PUNCH_AUTO_RESULT_MSG, pushParam);
        } catch (Exception exception) {
            log.error("自动打卡成功通知推送失败，eventId={}, userId={}", eventId, user.getUserId(), exception);
        }
    }

    /**
     * 查询当前设备自动打卡设置。
     *
     * @param deviceId 设备标识
     * @return 自动打卡设置
     */
    public BaseResult<HrAttAutoDeviceSwitchRespVo> autoSetting(String deviceId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttDeviceBind bind = hrAttPunchValidateService.findActiveBinding(user.getOrgId(), user.getUserId(), deviceId);
        HrAttAutoDeviceSwitchRespVo response = new HrAttAutoDeviceSwitchRespVo();
        response.setDeviceId(deviceId);
        response.setBoundFlag(bind == null ? 0 : 1);
        response.setAutoPunchFlag(bind == null ? 0 : bind.getAutoPunchFlag());
        response.setDeviceSummary(bind == null ? null : bind.getDeviceSummary());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 保存当前设备自动打卡设置（双入口绑定之一：支持未打卡前直接建立绑定）。
     *
     * @param reqVo 设置请求
     * @return 保存结果
     */
    public BaseResult<HrAttAutoDeviceSwitchRespVo> saveAutoSetting(HrAttAutoDeviceSwitchReqVo reqVo) {
        // 自动打卡设置会建立设备绑定，切换账号时禁止为下属绑定当前设备
        if (SecurityUtil.isCheckLoginUser()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (reqVo.getAutoPunchFlag() == null || (reqVo.getAutoPunchFlag() != 0 && reqVo.getAutoPunchFlag() != 1)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        hrAttDeviceBindService.bindDevice(user.getOrgId(), user.getTenantId(), user.getUserId(),
                null, reqVo.getDeviceId(), reqVo.getDeviceSummary(), reqVo.getAutoPunchFlag(), false);
        return autoSetting(reqVo.getDeviceId());
    }

    /**
     * APP 状态变化时尝试自动打卡，先校验当前设备绑定及自动打卡开关。
     *
     * @param reqVo 自动触发请求
     * @return 触发结果
     */
    public BaseResult<Boolean> autoTrigger(HrAttAutoTriggerReqVo reqVo) {
        // 必须置于自动触发异常捕获之外，避免安全拒绝被转换为普通未打卡结果
        if (SecurityUtil.isCheckLoginUser()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        log.info("自动打卡触发，userId={}，deviceId={}，ssidPresent={}，bssidPresent={}，longitudePresent={}，latitudePresent={}",
                user.getUserId(), reqVo.getDeviceId(), StrUtil.isNotBlank(reqVo.getWifiSsid()),
                StrUtil.isNotBlank(reqVo.getWifiBssid()), reqVo.getLongitude() != null, reqVo.getLatitude() != null);
        try {
            // 1. 未绑定或未开启自动打卡时直接返回，不加载考勤配置和节点。
            hrAttPunchValidateService.requireAutoEnabled(user.getOrgId(), user.getUserId(), reqVo.getDeviceId());
            // 2. 直接查可打卡节点，不依赖页面初始化接口；统一写入入口仍保留最终设备校验。
            HrAttDayNode node = findAutoPunchNode(user);
            if (node == null) {
                log.info("自动打卡未尝试范围匹配，userId={}，deviceId={}，原因=无窗口内未完成的必打节点",
                        user.getUserId(), reqVo.getDeviceId());
                return BaseResult.ofSuccess(Boolean.FALSE);
            }
            HrAttPunchSubmitReqVo submit = new HrAttPunchSubmitReqVo();
            BeanUtil.copyProperties(reqVo, submit);
            submit.setOperateType(3);
            submit.setNodeId(node.getId());
            submit.setGroupVersionId(node.getGroupVersionId());
            // 实际方式由统一现场校验写入服务端上下文，不由请求指定。
            submit.setFieldFlag(0);
            // 复用统一打卡入口：write 内置自动打卡校验，事务后自动打卡通知等后置处理自动继承
            punch(submit);
            log.info("自动打卡成功，userId={}，deviceId={}，nodeId={}，groupVersionId={}",
                    user.getUserId(), reqVo.getDeviceId(), node.getId(), submit.getGroupVersionId());
            return BaseResult.ofSuccess(Boolean.TRUE);
        } catch (ServiceException e) {
            // 设备未绑定/未开启自动打卡、窗口未开放等校验未过：不打扰前端，统一返回失败
            log.info("自动打卡未成功，userId={}, deviceId={}, msg={}",
                    user.getUserId(), reqVo.getDeviceId(), e.getMessage());
            return BaseResult.ofSuccess(Boolean.FALSE);
        } catch (Exception e) {
            log.error("自动打卡异常，userId={}, deviceId={}", user.getUserId(), reqVo.getDeviceId(), e);
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
    }

    /**
     * 查找当前时刻可自动打卡的节点（不依赖页面初始化接口）。
     *
     * <p>范围：今日全部 + 昨日跨日且窗口仍开放的节点；条件：未打卡且当前时间在打卡窗口内。</p>
     *
     * @param user 当前用户
     * @return 可打卡节点；不存在返回 null
     */
    private HrAttDayNode findAutoPunchNode(SimpleUserInfo user) {
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        Date now = new Date();
        List<HrAttDayNode> nodes = loadPageNodes(user, today, now, null, null);
        Map<Long, List<HrAttPunchEvent>> pendingEvents = punchUpdateService.pendingEvents(user, nodes);
        return nodes.stream()
                .filter(HrAttPunchFactMatcher::requiresPunch)
                .filter(node -> node.getActualTime() == null)
                .filter(node -> !pendingEvents.containsKey(node.getId()))
                .filter(node -> Integer.valueOf(2).equals(resolveNodePageStatus(node, nodes, now)))
                .findFirst()
                .orElse(null);
    }

    /**
     * 查询当前人员可见考勤规则。
     *
     * @return 当前规则
     */
    public BaseResult<HrAttPunchRuleRespVo> rule() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Date applicableDate = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        // 1. 解析当前唯一考勤组并校验个人规则查看开关
        HrAttScopeOwnerVo owner = hrAttScopeResolver.resolveOne(user.getOrgId(), user.getUserId());
        if (owner.getGroupId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NO_GROUP);
        }
        HrAttPunchPageContext page = hrAttAttendanceContextService
                .loadPage(owner, user.getOrgId(), applicableDate);
        if (page.getGroup() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NO_GROUP);
        }
        if (!Integer.valueOf(1).equals(page.getGroup().getViewRuleFlag())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_RULE_FORBIDDEN);
        }

        // 2. 回填考勤组、工作周、地点、Wi-Fi 和申请打卡规则
        HrAttPunchRuleRespVo response = new HrAttPunchRuleRespVo();
        BeanUtil.copyProperties(page.getGroup(), response);
        response.setApplicableDate(applicableDate);
        response.setDateType(page.getDayRule() == null ? null : page.getDayRule().getDateType());
        response.setGroupVersionId(page.getGroupVersionId());
        List<HrAttGroupWorkdayRespVo> workdays = page.getWorkdays().stream().map(row -> {
            HrAttGroupWorkdayRespVo value = BeanUtil.copyProperties(row, HrAttGroupWorkdayRespVo.class);
            HrAttShift frozen = page.getShifts().stream().map(HrAttShiftRuleSnapshot::getShift)
                    .filter(item -> Objects.equals(item.getShiftVersionId(), row.getShiftVersionId())).findFirst().orElse(null);
            if (frozen != null) {
                value.setShiftName(frozen.getShiftName());
                value.setTimeSummary(frozen.getTimeSummary());
            }
            return value;
        }).toList();
        response.setWorkdayShifts(hrAttGroupService.buildWorkdayLines(workdays));
        response.setPlaces(toRulePlaces(page.getPlaces()));
        response.setWifis(page.getWifis().stream()
                .map(HrAttGroupWifiRespVo::getSsid)
                .toList());

        // 3. 只返回当天班次；工作时段和休息时段按开始时间合并返回
        HrAttShift shift = page.getDayRule() == null ? null : page.getDayRule().getShift();
        if (shift != null) {
            BeanUtil.copyProperties(shift, response);
            Long shiftId = shift.getId();
            response.setShiftId(shiftId);
            response.setTimeSegments(buildRuleTimeSegments(page.getShiftSnapshot()));
        } else {
            response.setTimeSegments(List.of());
        }
        return BaseResult.ofSuccess(response);
    }

    private List<HrAttPunchRulePlaceRespVo> toRulePlaces(List<HrAttGroupPlaceRespVo> places) {
        return places.stream().map(place -> {
            HrAttPunchRulePlaceRespVo result = new HrAttPunchRulePlaceRespVo();
            result.setPlaceName(place.getPlaceName());
            result.setAddress(place.getAddress());
            result.setValidRangeMeter(place.getValidRangeMeter());
            return result;
        }).toList();
    }

    private List<HrAttPunchRuleTimeRespVo> buildRuleTimeSegments(HrAttShiftRuleSnapshot snapshot) {
        List<HrAttPunchRuleTimeRespVo> result = new ArrayList<>();
        List<HrAttShiftRest> rests = snapshot == null ? List.of() : snapshot.getRests();
        for (HrAttShiftSegment segment : snapshot == null ? List.<HrAttShiftSegment>of() : snapshot.getSegments()) {
            HrAttPunchRuleTimeRespVo item = new HrAttPunchRuleTimeRespVo();
            item.setSegmentNo(segment.getSegmentNo());
            item.setOnTime(segment.getOnTime());
            item.setOffTime(segment.getOffTime());
            item.setOffNextDayFlag(segment.getOffNextDayFlag());
            item.setOnPunchFlag(segment.getOnPunchFlag());
            item.setOnEarlyMinutes(segment.getOnEarlyMinutes());
            item.setOnLateMinutes(segment.getOnLateMinutes());
            item.setOnAbsentMinutes(segment.getOnAbsentMinutes());
            item.setOffPunchFlag(segment.getOffPunchFlag());
            item.setOffDelayMinutes(segment.getOffDelayMinutes());
            item.setOffEarlyMinutes(segment.getOffEarlyMinutes());
            item.setRests(rests.stream()
                    .filter(rest -> isRestInSegment(rest, segment))
                    .map(this::toRuleRest)
                    .toList());
            result.add(item);
        }
        return result;
    }

    private HrAttPunchRuleRestRespVo toRuleRest(HrAttShiftRest rest) {
        HrAttPunchRuleRestRespVo result = new HrAttPunchRuleRestRespVo();
        result.setRestNo(rest.getRestNo());
        result.setStartTime(rest.getStartTime());
        result.setEndTime(rest.getEndTime());
        result.setEndNextDayFlag(rest.getEndNextDayFlag());
        result.setCountWorkFlag(rest.getCountWorkFlag());
        return result;
    }

    private boolean isRestInSegment(HrAttShiftRest rest, HrAttShiftSegment segment) {
        if (rest.getStartTime() == null || segment.getOnTime() == null || segment.getOffTime() == null) {
            return false;
        }
        int segmentStart = minuteOfDay(segment.getOnTime());
        int segmentEnd = minuteOfDay(segment.getOffTime())
                + (Integer.valueOf(1).equals(segment.getOffNextDayFlag()) ? 1440 : 0);
        int restStart = minuteOfDay(rest.getStartTime());
        if (restStart < segmentStart && segmentEnd > 1440) {
            restStart += 1440;
        }
        return restStart >= segmentStart && restStart <= segmentEnd;
    }

    private int minuteOfDay(Date value) {
        return HrAttBusinessDate.localDateTime(value).getHour() * 60 + HrAttBusinessDate.localDateTime(value).getMinute();
    }

    /**
     * 分页查询本人打卡事实。
     *
     * @param reqVo 查询请求
     * @return 打卡事实分页
     */
    public BaseResult<Page<HrAttPunchRecordPageRespVo>> recordPage(HrAttPunchRecordPageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Page<HrAttPunchRecordPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(hrAttPunchEventMapper.selectAppPage(page, reqVo,
                user.getUserId(), user.getOrgId()));
    }

    /**
     * 查询本人打卡事实详情。
     *
     * @param eventId 打卡事实ID
     * @return 事实详情
     */
    public BaseResult<HrAttPunchRecordDetailRespVo> recordDetail(Long eventId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttPunchEvent event = hrAttPunchEventMapper.selectById(eventId);
        if (event == null || !Objects.equals(event.getOrgId(), user.getOrgId())
                || !Objects.equals(event.getUserId(), user.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttPunchRecordDetailRespVo response = new HrAttPunchRecordDetailRespVo();
        BeanUtil.copyProperties(event, response);
        response.setEventId(event.getId());
        response.setLongitude(event.getLongitude() == null ? null : event.getLongitude().doubleValue());
        response.setLatitude(event.getLatitude() == null ? null : event.getLatitude().doubleValue());
        response.setLocationAccuracy(event.getLocationAccuracy() == null
                ? null : event.getLocationAccuracy().doubleValue());
        response.setPhotoFileIds(sysFileService.queryFilesByObjIdAndType(eventId,
                        FileObjTypeEnum.HR_ATT_PUNCH_PHOTO.getObjType())
                .stream().map(SysFile::getFileId).toList());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 构建页面基础响应：服务端时间、业务日期、员工/部门/组摘要，并统一回填自动打卡开关。
     *
     * @param owner    归属解析结果
     * @param user     当前用户
     * @param today    当前业务日期（当天零点）
     * @param deviceId 当前设备ID
     * @return 基础页面响应
     */
    private HrAttPunchInitRespVo buildBasePage(HrAttScopeOwnerVo owner, SimpleUserInfo user, Date today, String deviceId) {
        HrAttPunchInitRespVo response = new HrAttPunchInitRespVo();
        response.setServerTime(new Date());
        response.setAttendanceDate(today);
        // 未归组短路时无归属信息，员工与部门字段留空由前端展示兜底
        if (owner != null) {
            response.setEmployeeId(owner.getEmployeeId());
            response.setEmployeeName(owner.getEmployeeName());
            response.setDeptId(owner.getDeptId());
            response.setDeptName(owner.getDeptName());
        }
        response.setAutoPunchFlag(autoFlag(user.getOrgId(), user.getUserId(), deviceId));
        return response;
    }

    /**
     * 复用本次请求的班次范围，一次读取首页四类生效申请，不查询申请统计或另装配置。
     *
     * @param response 首页响应，日期由服务端生成
     * @param user 登录用户
     * @param core 本次已装载的业务日配置
     */
    private void fillApplications(HrAttPunchInitRespVo response, SimpleUserInfo user, HrAttPunchDayContext core) {
        Date from = response.getAttendanceDate();
        HrAttShiftRuleSnapshot shift = core.getShiftSnapshot();
        Date to = HrAttDayCalcService.applyRangeEnd(from, shift == null ? List.of() : shift.getSegments());
        response.setApplications(hrAttApplyMapper.selectCurrentApplications(user.getOrgId(), user.getUserId(),
                HrAttBusinessDate.of(from), from, to));
    }

    /**
     * 早退出口：节点置空、页面配置清空、保留生效申请、写入指定 pageStatus。
     *
     * @param response 页面响应
     * @param status   页面状态枚举
     * @return 成功包装的空页响应
     */
    private BaseResult<HrAttPunchInitRespVo> successWithEmptyPage(HrAttPunchInitRespVo response,
                                                                  HrAttPunchPageStatusEnum status) {
        response.setPageStatus(status.getCode());
        clearPageConfig(response);
        response.setNodes(List.of());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 清空页面配置与节点，供无组/无需打卡等早退出口复用。
     *
     * @param response 页面响应
     */
    private void clearPageConfig(HrAttPunchInitRespVo response) {
        response.setAvailableMethods(List.of());
        response.setPlaces(List.of());
        response.setWifis(List.of());
        response.setNodes(List.of());
    }

    /**
     * 将页面上下文（组配置/班次/可用方式/地点/Wi-Fi/外勤开关）回填到响应。
     *
     * @param response 页面响应
     * @param page     页面上下文
     */
    private void fillPageConfig(HrAttPunchInitRespVo response, HrAttPunchPageContext page) {
        response.setGroupVersionId(page.getGroupVersionId());
        HrAttGroup group = page.getGroup();
        if (group == null) {
            clearPageConfig(response);
            return;
        }
        response.setGroupName(group.getGroupName());
        response.setViewRuleFlag(group.getViewRuleFlag());
        // 外勤四开关平铺（是否外勤/备注/拍照/审批）
        response.setFieldPunchFlag(group.getFieldPunchFlag());
        response.setFieldRemarkFlag(group.getFieldRemarkFlag());
        response.setFieldPhotoFlag(group.getFieldPhotoFlag());
        response.setFieldApprovalFlag(group.getFieldApprovalFlag());
        if (page.getDayRule() != null && page.getDayRule().getShift() != null) {
            response.setShiftId(page.getDayRule().getShift().getId());
            response.setShiftName(page.getDayRule().getShift().getShiftName());
        }
        response.setAvailableMethods(page.getAvailableMethods());
        response.setPlaces(page.getPlaces());
        response.setWifis(page.getWifis());
    }

    /**
     * 装配页面节点及其有效、被更新和待审批事实。
     */
    private void fillNodes(HrAttPunchInitRespVo response, SimpleUserInfo user, List<HrAttDayNode> nodes,
                           Map<Long, HrAttPunchEvent> eventMap, Map<Long, List<HrAttPunchEvent>> pendingEvents,
                           Date now) {
        Map<String, List<HrAttPunchEvent>> updatedMap = loadUpdatedEventMap(nodes, user.getOrgId(), user.getUserId());
        response.setNodes(nodes.stream()
                .map(node -> toNodeResponse(node, eventMap, updatedMap,
                        pendingEvents.getOrDefault(node.getId(), List.of()), nodes, now))
                .toList());
    }

    /**
     * 读取今日全部及相邻日期已开放节点；日窗口只筛候选，最终按每个节点窗口过滤。
     *
     * <p>只读：缓存与库中均无节点时直接返回空，不在此触发重算。节点重建由考勤组配置变更后的
     * 异步重算与打卡写入路径负责，避免 GET 接口产生写副作用并改动历史 nodeId。</p>
     *
     * @param user  当前用户
     * @param today 当前业务日期
     * @param now   当前时间（统一取一次）
     * @param core  本次请求已装载的当天配置，相邻日期独立读取
     * @param adjacentContexts 收集本次读取的相邻日配置，自动打卡选节点时可空
     * @return 排序后的节点列表
     */
    private List<HrAttDayNode> loadPageNodes(SimpleUserInfo user, Date today, Date now, HrAttPunchDayContext core,
                                            Map<LocalDate, HrAttPunchDayContext> adjacentContexts) {
        List<HrAttDayNode> nodes = new ArrayList<>(hrAttDayCalcService.listReadonly(user, today, core));
        nodes.addAll(hrAttDayCalcService.listOpenAdjacentNodes(user, today, now, adjacentContexts));
        nodes.removeIf(node -> !HrAttDayNodeComposer.isValid(node));
        nodes.sort(Comparator.comparing((HrAttDayNode node) -> node.getScheduledTime() == null
                ? node.getAttendanceDate() : node.getScheduledTime())
                .thenComparing(HrAttDayNode::getNodeDirection, Comparator.nullsLast(Integer::compareTo)));
        return nodes;
    }

    /**
     * 终态页面状态：可用方式为空 → 未配置打卡方式，否则正常。
     *
     * @param response 页面响应
     * @return 页面状态编码
     */
    private Integer resolvePageStatus(HrAttPunchInitRespVo response) {
        boolean noMethod = response.getAvailableMethods() == null || response.getAvailableMethods().isEmpty();
        return noMethod ? HrAttPunchPageStatusEnum.NO_METHOD.getCode() : HrAttPunchPageStatusEnum.NORMAL.getCode();
    }

    /**
     * 将单个节点映射为响应节点，填充当前打卡、更新历史和节点状态。
     *
     * @param node       打卡节点
     * @param eventMap   有效事实映射
     * @param updatedMap 被更新事实分组
     * @param pending    节点待审批外勤事实，按打卡时间倒序
     * @param nodes      首页所含业务日节点
     * @param now        当前时间（统一取一次，避免节点间状态不一致）
     * @return 节点响应
     */
    private HrAttPunchNodeRespVo toNodeResponse(HrAttDayNode node, Map<Long, HrAttPunchEvent> eventMap,
                                                Map<String, List<HrAttPunchEvent>> updatedMap,
                                                List<HrAttPunchEvent> pending, List<HrAttDayNode> nodes, Date now) {
        HrAttPunchNodeRespVo response = new HrAttPunchNodeRespVo();
        BeanUtil.copyProperties(node, response);
        response.setNodeResult(Integer.valueOf(1).equals(node.getExemptFlag())
                ? null : HrAttNodeResultEnum.normalize(node.getNodeResult()));
        response.setNodeId(node.getId());
        // 跨日班次的 attendanceDate 是业务日，scheduledTime 落在次日，需单独给出日历日供前端拼装
        response.setScheduledDate(beginOfDay(node.getScheduledTime()));
        response.setActualDate(beginOfDay(node.getActualTime()));
        HrAttPunchEvent pendingEvent = pending.isEmpty() ? null : pending.get(0);
        fillCurrentEvent(response, node, eventMap, pendingEvent);
        fillUpdatedEvents(response, node, updatedMap);
        response.setNodeStatus(pendingEvent == null ? resolveNodePageStatus(node, nodes, now) : Integer.valueOf(3));
        response.setUpdateAllowedFlag(isUpdateAllowed(node, nodes, eventMap, pending, now) ? 1 : 0);
        return response;
    }

    /**
     * 取时间的日历日部分；时间为空返回 null。
     *
     * @param time 时间
     * @return 该时间所在自然日的零点，或 null
     */
    private Date beginOfDay(Date time) {
        return time == null ? null : HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(time));
    }

    /**
     * 展示最新待审批外勤，节点实际时间及 eventId 保留已生效的事实。
     */
    private void fillCurrentEvent(HrAttPunchNodeRespVo response, HrAttDayNode node,
                                  Map<Long, HrAttPunchEvent> eventMap, HrAttPunchEvent pendingEvent) {
        Long eventId = isEventEvidence(node) ? node.getEvidenceId() : null;
        response.setEventId(eventId);
        HrAttPunchEvent effectiveEvent = eventId == null ? null : eventMap.get(eventId);
        HrAttPunchEvent displayEvent = pendingEvent != null ? pendingEvent : effectiveEvent;
        if (displayEvent != null) {
            response.setFieldFlag(displayEvent.getFieldFlag());
            response.setLocationName(displayEvent.getLocationName());
            response.setUpdatedFlag(displayEvent.getUpdatedFlag());
            response.setPunchMethod(displayEvent.getMethod());
            response.setTriggerType(displayEvent.getTriggerType());
            response.setWifiSsid(displayEvent.getWifiSsid());
        }
        if (pendingEvent != null) {
            response.setPendingFieldEventId(pendingEvent.getId());
            response.setPendingFieldTime(pendingEvent.getEventTime());
            response.setPendingFieldApprovalStatus(PcsFlowStateEnum.PENDING.getCode());
        }
    }

    /**
     * 挂载该节点对应的被更新失效事实，包含已被替换的外勤打卡。
     *
     * @param response   节点响应
     * @param node       打卡节点
     * @param updatedMap 被更新事实分组
     */
    private void fillUpdatedEvents(HrAttPunchNodeRespVo response, HrAttDayNode node,
                                   Map<String, List<HrAttPunchEvent>> updatedMap) {
        List<HrAttPunchEvent> updatedEvents = updatedMap.get(updatedEventKey(node));
        if (updatedEvents == null || updatedEvents.isEmpty()) {
            response.setUpdatedEvents(List.of());
            return;
        }
        response.setUpdatedEvents(updatedEvents.stream().map(this::toUpdatedEvent).toList());
    }

    /**
     * 节点页面状态：已打卡 → 3；窗口未开 → 1；窗口已关 → 4；窗口内未打卡 → 2。
     *
     * @param node 打卡节点
     * @param now  当前时间
     * @return 节点页面状态编码
     */
    private Integer resolveNodePageStatus(HrAttDayNode node, List<HrAttDayNode> nodes, Date now) {
        if (HrAttDayNodeComposer.isUnscheduledOvertime(node) && Integer.valueOf(1).equals(node.getExemptFlag())) {
            return null;
        }
        if (!HrAttDayNodeComposer.isValid(node)) {
            return 4;
        }
        if (node.getActualTime() != null) {
            return 3;
        }
        Date start = HrAttDayNodeComposer.effectiveWindowStart(node, nodes);
        if (start != null && now.before(start)) {
            return 1;
        }
        if (HrAttDayNodeComposer.windowExpired(node, now)) {
            return 4;
        }
        if (HrAttDayNodeComposer.isUnscheduledOvertime(node) && start == null) {
            return 1;
        }
        return 2;
    }

    /**
     * 按与提交相同的规则判定首页节点是否可更新。
     */
    private boolean isUpdateAllowed(HrAttDayNode node, List<HrAttDayNode> nodes, Map<Long, HrAttPunchEvent> eventMap,
                                    List<HrAttPunchEvent> pending, Date now) {
        HrAttPunchEvent effective = isEventEvidence(node) && node.getEvidenceId() != null
                ? eventMap.get(node.getEvidenceId()) : null;
        return HrAttPunchUpdateService.updateError(node, HrAttDayNodeComposer.effectiveWindowStart(node, nodes),
                effective, pending, now) == null;
    }

    /**
     * 默认节点：当前业务日内窗口开放且未完成的最早节点（PRD §3.2.1.4）。
     *
     * <p>先在今日节点内取，今日无命中时回退到全部节点，保证仅昨日跨日节点开放的场景仍可打卡。</p>
     *
     * @param nodes 按计划时间排序的节点列表（今日+昨日跨日）
     * @param today 当前业务日期
     * @param now   当前时间（统一取一次，避免与节点状态判定时间不一致）
     * @param pendingEvents 待审批外勤节点与事实
     * @return 默认节点ID，无则 null
     */
    private Long defaultNodeId(List<HrAttDayNode> nodes, Date today, Date now,
                               Map<Long, List<HrAttPunchEvent>> pendingEvents) {
        List<HrAttDayNode> todayNodes = nodes.stream()
                .filter(node -> HrAttBusinessDate.isSameDay(node.getAttendanceDate(), today))
                .toList();
        Long todayDefault = firstOpenNodeId(todayNodes, now, pendingEvents);
        return todayDefault != null ? todayDefault : firstOpenNodeId(nodes, now, pendingEvents);
    }

    /**
     * 取窗口开放且未完成的第一个节点ID。
     *
     * @param nodes 按计划时间排序的节点列表
     * @param now   当前时间
     * @param pendingEvents 待审批外勤节点与事实
     * @return 命中的节点ID，无则 null
     */
    private Long firstOpenNodeId(List<HrAttDayNode> nodes, Date now,
                                 Map<Long, List<HrAttPunchEvent>> pendingEvents) {
        return nodes.stream()
                .filter(HrAttPunchFactMatcher::requiresPunch)
                .filter(node -> !pendingEvents.containsKey(node.getId()))
                .filter(node -> node.getWindowStart() != null && node.getWindowEnd() != null
                        && Integer.valueOf(2).equals(resolveNodePageStatus(node, nodes, now)))
                .map(HrAttDayNode::getId)
                .findFirst()
                .orElse(null);
    }

    private boolean isEventEvidence(HrAttDayNode node) {
        return Integer.valueOf(2).equals(node.getEvidenceType())
                || Integer.valueOf(3).equals(node.getEvidenceType());
    }

    /**
     * 批量取回已打卡节点的有效打卡事实（按 id 映射），供节点回填打卡方式与地点。
     *
     * @param nodes 当日及跨日节点
     * @param orgId 组织ID
     * @return 打卡事实ID → 事实
     */
    private Map<Long, HrAttPunchEvent> loadEventMap(List<HrAttDayNode> nodes, Long orgId) {
        List<Long> eventIds = nodes.stream()
                .filter(this::isEventEvidence)
                .map(HrAttDayNode::getEvidenceId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (eventIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return hrAttPunchEventMapper.selectList(new LambdaQueryWrapper<HrAttPunchEvent>()
                        .in(HrAttPunchEvent::getId, eventIds)
                        .eq(HrAttPunchEvent::getOrgId, orgId)
                        .eq(HrAttPunchEvent::getValidStatus, 1))
                .stream().collect(Collectors.toMap(HrAttPunchEvent::getId, event -> event));
    }

    /**
     * 批量取回页面节点对应的被更新失效事实（valid_status=2 且 invalid_reason_type=1）。
     *
     * @param nodes  当日及跨日节点
     * @param orgId  组织ID
     * @param userId 组织用户ID
     * @return 业务日|方向|计划时间 键 → 失效事实列表
     */
    private Map<String, List<HrAttPunchEvent>> loadUpdatedEventMap(List<HrAttDayNode> nodes, Long orgId, Long userId) {
        if (nodes.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Date> dates = nodes.stream().map(HrAttDayNode::getAttendanceDate)
                .filter(Objects::nonNull).distinct().toList();
        if (dates.isEmpty()) {
            return Collections.emptyMap();
        }
        // 仅取当前用户已被更新替代的旧事实；日期覆盖今日与昨日跨日节点
        return hrAttPunchEventMapper.selectList(new LambdaQueryWrapper<HrAttPunchEvent>()
                        .in(HrAttPunchEvent::getAttendanceDate, dates)
                        .eq(HrAttPunchEvent::getOrgId, orgId)
                        .eq(HrAttPunchEvent::getUserId, userId)
                        .eq(HrAttPunchEvent::getValidStatus, 2)
                        .eq(HrAttPunchEvent::getInvalidReasonType, 1))
                .stream().collect(Collectors.groupingBy(this::updatedEventKey));
    }

    /**
     * 被更新事实分组键：业务日 + 方向 + 目标计划时间（与节点同构对齐）。
     *
     * @param event 打卡事实
     * @return 分组键
     */
    private String updatedEventKey(HrAttPunchEvent event) {
        return HrAttBusinessDate.text(HrAttBusinessDate.of(event.getAttendanceDate()))
                + "|" + event.getEventType()
                + "|" + (event.getTargetScheduledTime() == null
                ? "" : DateUtil.format(event.getTargetScheduledTime(), "yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 节点分组键：业务日 + 方向 + 计划时间。
     *
     * @param node 打卡节点
     * @return 分组键
     */
    private String updatedEventKey(HrAttDayNode node) {
        return HrAttBusinessDate.text(HrAttBusinessDate.of(node.getAttendanceDate()))
                + "|" + node.getNodeDirection()
                + "|" + (node.getScheduledTime() == null
                ? "" : DateUtil.format(node.getScheduledTime(), "yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 失效事实映射为节点时间线摘要。
     *
     * @param event 失效打卡事实
     * @return 被更新事实摘要
     */
    private HrAttPunchUpdatedEventVo toUpdatedEvent(HrAttPunchEvent event) {
        HrAttPunchUpdatedEventVo vo = new HrAttPunchUpdatedEventVo();
        vo.setEventId(event.getId());
        vo.setEventTime(event.getEventTime());
        vo.setMethod(event.getMethod());
        vo.setTriggerType(event.getTriggerType());
        vo.setFieldFlag(event.getFieldFlag());
        vo.setLocationName(event.getLocationName());
        vo.setInvalidReasonType(event.getInvalidReasonType());
        return vo;
    }

    private Integer autoFlag(Long orgId, Long userId, String deviceId) {
        if (deviceId == null) {
            return 0;
        }
        HrAttDeviceBind bind = hrAttPunchValidateService.findActiveBinding(orgId, userId, deviceId);
        return bind == null || bind.getAutoPunchFlag() == null ? 0 : bind.getAutoPunchFlag();
    }
}
