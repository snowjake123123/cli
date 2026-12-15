package com.huake.erp.co.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoTaskManageMapper;
import com.huake.erp.co.entity.CoHoliday;
import com.huake.erp.co.entity.CoTaskComment;
import com.huake.erp.co.entity.CoTaskCommentUser;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.entity.CoTaskStateLog;
import com.huake.erp.co.entity.CoTaskTagReference;
import com.huake.erp.co.entity.CoWorkTime;
import com.huake.erp.co.enums.CoRelationTypeEnum;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.task.CoTaskCommentVo;
import com.huake.erp.co.vo.req.task.CoTaskDeleteVo;
import com.huake.erp.co.vo.req.task.CoTaskManageEditVo;
import com.huake.erp.co.vo.req.task.CoTaskManageListReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.co.vo.req.work.CoWorkHourReqVo;
import com.huake.erp.co.vo.resp.task.CoTaskCountRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManageFunnelRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManageVo;
import com.huake.erp.co.vo.resp.task.CoTaskRelatedCountRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourPageRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.contants.TaskConstants;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeCollUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.I18nParamBuilder;
import com.huake.erp.job.vo.XxlJobInsertVo;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.ParticipantTypeEnum;
import com.huake.erp.model.base.enums.ScheduleObjTypeEnum;
import com.huake.erp.model.base.enums.TaskBaseEnum;
import com.huake.erp.model.base.enums.TaskSourceEnum;
import com.huake.erp.model.base.enums.TaskStateEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.schedule.service.XxlJobInfoService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 任务管理表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
@Slf4j
@FileObjTypeData(objType = {FileObjTypeEnum.TASK_MANAGE, FileObjTypeEnum.TASK_MANAGE_CONTENT})
public class CoTaskManageService extends ServiceImpl<CoTaskManageMapper, CoTaskManage> implements IFileObjService {
    @Resource
    private CoTaskParticipantService taskParticipantService;
    @Resource
    private CoTaskCommentService coTaskCommentService;
    @Resource
    private CoTaskCommentUserService coTaskCommentUserService;
    @Resource
    private CoCollaborativeOfficeService collaborativeOfficeService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private CoTaskStateLogService coTaskStateLogService;
    @Resource
    private CoTaskTagService coTaskTagService;
    @Resource
    private CoTaskTagReferenceService tagReferenceService;
    @Resource
    private CoWorkTimeService coWorkTimeService;
    @Resource
    private CoHolidayService coHolidayService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private XxlJobInfoService xxlJobInfoService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 转换分钟数到小时数（0.5h）
     *
     * @param actualSeconds 实际工作分钟数
     * @return double 小时数
     */
    private static double convertToHalfHours(double actualSeconds) {
        if (actualSeconds <= 0) {
            return 0;
        }
        // 将秒转换为小时
        double hours = actualSeconds / 3600.0;
        // 向上取整到最近的0.5小时
        return Math.ceil(hours / 0.5) * 0.5;
    }

    /**
     * 计算非工作日天数
     */
    private static long countNonWorkingDays(LocalDate startDate, LocalDate endDate, List<LocalDate> holidayDates,
                                            List<LocalDate> makeupWorkDates) {
        long nonWorkingDays = 0;
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            if ((isWeekend(date) && !makeupWorkDates.contains(date)) || holidayDates.contains(date)) {
                nonWorkingDays++;
            }
        }
        return nonWorkingDays;
    }

    /**
     * 判断是否为周末
     */
    private static boolean isWeekend(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    /**
     * 计算单日有效工时
     */
    private static double calculateDailyWorkHours(CoWorkTime coWorkTime) {
        LocalTime startWork = coWorkTime.getStartWorkTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalTime endWork = coWorkTime.getEndWorkTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        double workSeconds = ChronoUnit.SECONDS.between(startWork, endWork);
        if (coWorkTime.getRest() && coWorkTime.getStartRestTime() != null && coWorkTime.getEndRestTime() != null) {
            LocalTime startRest = coWorkTime.getStartRestTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
            LocalTime endRest = coWorkTime.getEndRestTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
            double restSeconds = ChronoUnit.SECONDS.between(startRest, endRest);
            workSeconds -= restSeconds;
        }
        return workSeconds;
    }

    /**
     * 计算指定时间段内的有效工时
     */
    private static double calculateEffectiveWorkHours(LocalDateTime startDateTime, LocalDateTime
            endDateTime, CoWorkTime coWorkTime) {
        LocalTime startWork = coWorkTime.getStartWorkTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalTime endWork = coWorkTime.getEndWorkTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalTime workStart = startDateTime.toLocalTime().isBefore(startWork) ? startWork : startDateTime.toLocalTime();
        LocalTime workEnd = endDateTime.toLocalTime().isAfter(endWork) ? endWork : endDateTime.toLocalTime();
        double workSeconds = ChronoUnit.SECONDS.between(workStart, workEnd);
        if (coWorkTime.getRest() && coWorkTime.getStartRestTime() != null && coWorkTime.getEndRestTime() != null) {
            LocalTime startRest = coWorkTime.getStartRestTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
            LocalTime endRest = coWorkTime.getEndRestTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
            if (!(workEnd.isBefore(startRest) || workStart.isAfter(endRest))) {
                LocalTime restStartOverlap = workStart.isBefore(startRest) ? startRest : workStart;
                LocalTime restEndOverlap = workEnd.isAfter(endRest) ? endRest : workEnd;
                double restSeconds = ChronoUnit.SECONDS.between(restStartOverlap, restEndOverlap);
                workSeconds -= restSeconds;
            }
        }
        return workSeconds;
    }

    /**
     * 任务管理-获取任务分类数量信息
     *
     * @return 获取任务分类数量信息
     */
    public BaseResult<CoTaskRelatedCountRespVo> taskRelatedCount(Long taskId) {
        CoTaskRelatedCountRespVo coTaskRelatedCountRespVo = new CoTaskRelatedCountRespVo();
        // 动态评论数量
        coTaskRelatedCountRespVo.setCommentNum(coTaskCommentService.selectCommentCountByTaskId(taskId));
        // 子任务数量
        coTaskRelatedCountRespVo.setSubTaskNum(baseMapper.selectFirstSubTaskCount(taskId));
        // 会议数量
        CoRelationReqVo reqVo = new CoRelationReqVo();
        reqVo.setObjectId(taskId);
        reqVo.setObjectType(CoRelationTypeEnum.TASK.getVal());
        reqVo.setRelationType(CoRelationTypeEnum.MEETING.getVal());
        coTaskRelatedCountRespVo.setConferenceNum(collaborativeOfficeService.getCountByRelationReqVo(reqVo));
        // 计划数量
        CoRelationReqVo planReqVo = new CoRelationReqVo();
        planReqVo.setObjectId(taskId);
        planReqVo.setObjectType(CoRelationTypeEnum.TASK.getVal());
        planReqVo.setRelationType(CoRelationTypeEnum.PLAN.getVal());
        coTaskRelatedCountRespVo.setPlanNum(collaborativeOfficeService.getCountByRelationReqVo(planReqVo));
        // 附件数量
        coTaskRelatedCountRespVo.setFileNum(fileRelatedSearchService.getFileCountByObjectId(taskId, FileObjTypeEnum.TASK_MANAGE.getObjType()));
        return BaseResult.ofSuccess(coTaskRelatedCountRespVo);
    }

    /**
     * 获取任务分类数量信息
     *
     * @return {@link BaseResult }<{@link CoTaskCountRespVo }>
     */
    public BaseResult<CoTaskCountRespVo> taskCount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskCountRespVo result = new CoTaskCountRespVo();
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        handlePageReqVo(pageReqVo, user);
        // 任务分类 0：全部 1：我负责的 2我参与的 3我创建的 4抄送我的 5待处理的 6进行中的 7已完成的 8已暂停的 9已关闭的
        pageReqVo.setCategory(0);
        // 全部统计：5待处理的 6进行中的
        pageReqVo.setStates(Lists.newArrayList(5, 6));
        // 全部任务
        Long total = baseMapper.countAllPermission(pageReqVo);
        result.setTotal(total);
        // 我负责的
        pageReqVo.setCategory(1);
        Long mainCount = baseMapper.countAllPermission(pageReqVo);
        result.setMainNum(mainCount);
        // 我参与的
        pageReqVo.setCategory(2);
        Long joinCount = baseMapper.countAllPermission(pageReqVo);
        result.setJoinNum(joinCount);
        // 我创建的
        pageReqVo.setCategory(3);
        Long createCount = baseMapper.countAllPermission(pageReqVo);
        result.setCreateNum(createCount);
        // 抄送我的
        pageReqVo.setCategory(4);
        Long remindCount = baseMapper.countAllPermission(pageReqVo);
        result.setRemindNum(remindCount);
        // 将状态置为null，查询全部
        pageReqVo.setStates(null);
        // 待处理的
        pageReqVo.setCategory(5);
        Long pendingCount = baseMapper.countAllPermission(pageReqVo);
        result.setPendingNum(pendingCount);
        // 进行中的
        pageReqVo.setCategory(6);
        Long doingCount = baseMapper.countAllPermission(pageReqVo);
        result.setDoingNum(doingCount);
        // 已完成的
        pageReqVo.setCategory(7);
        Long finishCount = baseMapper.countAllPermission(pageReqVo);
        result.setFinishNum(finishCount);
        // 已暂停的
        pageReqVo.setCategory(8);
        Long pauseCount = baseMapper.countAllPermission(pageReqVo);
        result.setPauseNum(pauseCount);
        // 已关闭的
        pageReqVo.setCategory(9);
        Long closeCount = baseMapper.countAllPermission(pageReqVo);
        result.setCloseNum(closeCount);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取分类分页信息
     *
     * @param pageReqVo 请求参数
     * @return 分页的分类数据
     */
    public BaseResult<Page<CoTaskManagePageRespVo>> page(CoTaskManagePageReqVo pageReqVo) {
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        Page<CoTaskManagePageRespVo> result = getCoTaskManagePageRespVoPage(pageReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 任务新增接口
     * 1.保存任务基础信息
     * 2.保存参与人员
     * 3.保存创建人操作记录
     *
     * @param coTaskManageEditVo 任务详情信息
     * @return 任务详情信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoTaskManageEditVo> insert(CoTaskManageEditVo coTaskManageEditVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        coTaskManageEditVo.setTaskId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.TASK_MANAGE, BizSourceBillTypeEnum.TASK,
                coTaskManageEditVo.getTaskId(), coTaskManageEditVo.getTaskCode(), user.getOrgId(), user.getTenantId());
        coTaskManageEditVo.setTaskCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 任务的校验逻辑
        BaseResult<CoTaskManageEditVo> baseResult = checkTaskData(coTaskManageEditVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 任务保存
        CoTaskManageEditVo saveTaskManageEditVo = doSave(coTaskManageEditVo, user);
        return BaseResult.ofSuccess(saveTaskManageEditVo);
    }

    /**
     * 执行保存操作
     *
     * @param coTaskManageEditVo 任务详情信息
     * @return 任务详情信息
     */
    private CoTaskManageEditVo doSave(CoTaskManageEditVo coTaskManageEditVo, SecurityUserInfo user) {
        if (Objects.isNull(coTaskManageEditVo.getTaskId())) {
            coTaskManageEditVo.setTaskId(IdWorker.getId());
        }
        // 任务负责人
        List<CoTaskParticipant> taskParticipants = coTaskManageEditVo.getTaskParticipants();
        List<Long> mainUserIds = taskParticipants.stream()
                .filter(t -> ParticipantTypeEnum.MAIN.getValue().equals(t.getType()))
                .map(CoTaskParticipant::getUserId)
                .toList();
        //保存主表数据
        CoTaskManage coTaskManage = new CoTaskManage();
        BeanUtils.copyProperties(coTaskManageEditVo, coTaskManage);
        coTaskManage.setState(TaskStateEnum.PENDING.getValue());
        coTaskManage.setProgress(NumberConstants.ZERO);
        coTaskManage.setSource(TaskSourceEnum.INSERT.getValue());
        coTaskManage.setSubTaskCount(NumberConstants.ZERO);
        Date now = new Date();
        coTaskManage.setCreateTime(now);
        coTaskManage.setOrgId(user.getOrgId());
        // 是否可更新
        checkIsUpdate(coTaskManage, user.getUserId(), mainUserIds.get(0));
        this.save(coTaskManage);
        coTaskManageEditVo.setTaskId(coTaskManage.getTaskId());
        //如果含有父任务,则增加父任务的子任务个数
        if (coTaskManageEditVo.getParentTaskId() != null) {
            // 更新父任务子任务数量
            baseMapper.incrSubOneTaskCount(coTaskManage.getParentTaskId());
        }
        // 保存文件关联关系
        sysFileService.updateFileRelated(coTaskManageEditVo.getFileReq(), coTaskManage.getTaskId());
        // 保存责任人和参与人信息
        taskParticipantService.saveParticipant(coTaskManageEditVo.getTaskParticipants(), coTaskManageEditVo.getTaskId(), user);
        // 保存任务动态评论信息 （增加xxx创建了任务）
        CoTaskComment createComment = new CoTaskComment();
        createComment.setId(IdWorker.getId());
        createComment.setTaskId(coTaskManage.getTaskId());
        createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
        createComment.setContent(StrFormatter.format(i18nConverter.convertConstant(TaskConstants.FIRST_TASK_DYNAMIC, UserLocaleContextHolder.getLocale()), user.getRealName()));
        createComment.setContentI18n(getTaskCommentCreateContent(user.getRealName()));
        createComment.setCreateTime(now);
        createComment.setCreateBy(user.getUserId());
        createComment.setTenantId(user.getTenantId());
        createComment.setUserIds(Lists.newArrayList(user.getUserId()));
        this.insertComments(Lists.newArrayList(createComment));
        // 保存标签
        tagReferenceService.buildAndSaveAll(coTaskManageEditVo.getTaskTags(), coTaskManage.getTaskId(), user);
        // 保存状态流转记录
        CoTaskStateLog coTaskStateLog = new CoTaskStateLog();
        coTaskStateLog.setTaskId(coTaskManage.getTaskId());
        coTaskStateLog.setTaskState(TaskStateEnum.PENDING.getValue());
        coTaskStateLog.setCreateBy(user.getUserId());
        coTaskStateLog.setStartTime(now);
        coTaskStateLog.setOrgId(user.getOrgId());
        coTaskStateLog.setTenantId(user.getTenantId());
        coTaskStateLogService.saveTaskStateLog(coTaskStateLog);
        // 发送新任务消息
        List<CoTaskParticipant> mainAndJoinParticipants = taskParticipants.stream()
                .filter(t -> ParticipantTypeEnum.MAIN.getValue().equals(t.getType()) || ParticipantTypeEnum.JOIN.getValue().equals(t.getType()))
                .collect(Collectors.toList());
        sendNewTaskMessage(Lists.newArrayList(coTaskManage), mainAndJoinParticipants);
        // 保存任务过期提醒任务
        saveTaskExpireJob(Lists.newArrayList(coTaskManage), now);
        return coTaskManageEditVo;
    }

    /**
     * 新增动态评论消息以及动态评论关联人
     *
     * @param coTaskComments 任务动态评论信息
     */
    public void insertComments(List<CoTaskComment> coTaskComments) {
        //封装动态评论关联人信息
        List<CoTaskCommentUser> coTaskCommentUsers = new ArrayList<>();
        for (CoTaskComment comment : coTaskComments) {
            List<Long> userDatas = comment.getUserIds();
            for (Long id : userDatas) {
                CoTaskCommentUser commentUser = new CoTaskCommentUser();
                commentUser.setId(IdWorker.getId());
                commentUser.setCommentId(comment.getId());
                commentUser.setUserId(id);
                commentUser.setCreateBy(comment.getCreateBy());
                commentUser.setCreateTime(new Date());
                commentUser.setTenantId(comment.getTenantId());
                coTaskCommentUsers.add(commentUser);
            }
        }
        coTaskCommentService.saveAll(coTaskComments);
        coTaskCommentUserService.saveAll(coTaskCommentUsers);
    }

    /**
     * 任务的校验逻辑
     *
     * @param coTaskManageEditVo 任务详情信息
     */
    private BaseResult<CoTaskManageEditVo> checkTaskData(CoTaskManageEditVo coTaskManageEditVo) {
        List<CoTaskParticipant> taskParticipants = coTaskManageEditVo.getTaskParticipants();
        if (CollUtil.isEmpty(taskParticipants)) {
            return BaseResult.ofFail(CoErrorCode.TASK_PARTICIPANTS_NOT_NULL);
        }
        Map<Integer, List<CoTaskParticipant>> taskParticipantsMap = taskParticipants.stream().collect(Collectors.groupingBy(CoTaskParticipant::getType));
        List<CoTaskParticipant> mains = taskParticipantsMap.get(ParticipantTypeEnum.MAIN.getValue());
        if (CollUtil.isEmpty(mains)) {
            return BaseResult.ofFail(CoErrorCode.TASK_MANAGER_NOT_NULL);
        }
        //任务计划开始时间不能大于任务计划结束时间
        if (Objects.nonNull(coTaskManageEditVo.getPlanBeginTime()) && Objects.nonNull(coTaskManageEditVo.getPlanEndTime())) {
            if (coTaskManageEditVo.getPlanBeginTime().after(coTaskManageEditVo.getPlanEndTime())) {
                return BaseResult.ofFail(CoErrorCode.TASK_START_NOT_LT_END_TIME);
            }
        }
        //预计工时判断，预计工时不能小于0.5
        if (Objects.nonNull(coTaskManageEditVo.getPlanWorkHour()) && coTaskManageEditVo.getPlanWorkHour() < 0.5) {
            return BaseResult.ofFail(CoErrorCode.TASK_ESTIMATED_WORK_HOUR);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 任务详情页接口
     *
     * @param taskId 任务id
     * @return 任务详情对象
     */
    public BaseResult<CoTaskManageVo> detail(Long taskId) {
        CoTaskManage coTaskManage = baseMapper.selectById(taskId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(coTaskManage)
                || !Objects.equals(coTaskManage.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskManageVo detailRespVo = new CoTaskManageVo();
        List<Long> userDatas = new ArrayList<>();
        Long createBy = coTaskManage.getCreateBy();
        userDatas.add(createBy);
        Map<Long, SysUser> userDataMap = sysUserQueryService.getUserMapByUserIds(userDatas);
        if (userDataMap.containsKey(coTaskManage.getCreateBy())) {
            coTaskManage.setCreateName(userDataMap.get(coTaskManage.getCreateBy()).getRealName());
        }
        BeanUtils.copyProperties(coTaskManage, detailRespVo);
        //参与人员
        List<CoTaskParticipant> coTaskParticipantList = taskParticipantService.lambdaQuery().eq(CoTaskParticipant::getTaskId, taskId).list();
        if (CollUtil.isNotEmpty(coTaskParticipantList)) {
            detailRespVo.setTaskParticipants(coTaskParticipantList);
            List<Long> userIds = coTaskParticipantList.stream().map(CoTaskParticipant::getUserId).toList();
            Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(userIds);
            coTaskParticipantList.forEach(taskParticipant -> {
                if (userMap.containsKey(taskParticipant.getUserId())) {
                    taskParticipant.setUserName(userMap.get(taskParticipant.getUserId()).getRealName());
                }
            });
        }
        //增加父任务编码和主题
        if (Objects.nonNull(coTaskManage.getParentTaskId())) {
            CoTaskManage parentManage = baseMapper.selectById(coTaskManage.getParentTaskId());
            detailRespVo.setParentTaskCode(parentManage.getTaskCode());
        }
        // 查询任务附件信息
        detailRespVo.setFileResps(fileRelatedSearchService.getFullFileByObjIdAndObjType(taskId, FileObjTypeEnum.TASK_MANAGE.getObjType()));
        //查询任务的标签
        List<CoTaskTagReferenceVo> tagReferenceVos = coTaskTagService.getTagByTaskIds(Lists.newArrayList(taskId));
        if (CollUtil.isNotEmpty(tagReferenceVos)) {
            detailRespVo.setTaskTags(tagReferenceVos);
        }
        // 更新read的
        updateIsRead(createBy, user.getUserId(), coTaskParticipantList);
        return BaseResult.ofSuccess(detailRespVo);
    }

    /**
     * 更新任务是否已读
     *
     * @param createBy              创建人
     * @param currentUserId         当前用户
     * @param coTaskParticipantList 参与人员列表
     */
    public void updateIsRead(Long createBy, Long currentUserId, List<CoTaskParticipant> coTaskParticipantList) {
        if (!createBy.equals(currentUserId)) {
            CoTaskParticipant readParticipant = null;
            Map<Integer, List<CoTaskParticipant>> readTaskParticipantMap = coTaskParticipantList.stream()
                    .filter(taskParticipant -> taskParticipant.getUserId().equals(currentUserId))
                    .collect(Collectors.groupingBy(CoTaskParticipant::getType));
            if (readTaskParticipantMap.containsKey(ParticipantTypeEnum.MAIN.getValue())) {
                readParticipant = readTaskParticipantMap.get(ParticipantTypeEnum.MAIN.getValue()).get(0);
            }
            if (Objects.isNull(readParticipant) && readTaskParticipantMap.containsKey(ParticipantTypeEnum.JOIN.getValue())) {
                readParticipant = readTaskParticipantMap.get(ParticipantTypeEnum.JOIN.getValue()).get(0);
            }
            if (Objects.isNull(readParticipant) && readTaskParticipantMap.containsKey(ParticipantTypeEnum.REMIND.getValue())) {
                readParticipant = readTaskParticipantMap.get(ParticipantTypeEnum.REMIND.getValue()).get(0);
            }
            if (Objects.nonNull(readParticipant) && !readParticipant.getIsRead()) {
                readParticipant.setIsRead(true);
                taskParticipantService.updateById(readParticipant);
            }
        }
    }

    /**
     * 增加动态信息
     *
     * @param taskId  任务id
     * @param content 评论内容
     */
    private void addComment(Long taskId, String content, I18nParam contentI18n, SecurityUserInfo user) {
        CoTaskComment createComment = new CoTaskComment();
        createComment.setId(IdWorker.getId());
        createComment.setTaskId(taskId);
        createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
        createComment.setContent(content);
        createComment.setContentI18n(contentI18n);
        createComment.setUserIds(Lists.newArrayList(user.getUserId()));
        createComment.setCreateTime(new Date());
        createComment.setCreateBy(user.getUserId());
        createComment.setTenantId(user.getTenantId());
        insertComments(Lists.newArrayList(createComment));
    }

    /**
     * 状态流转业务逻辑
     *
     * @param coTaskManageEditVo 任务编辑对象
     * @param oldTaskManage      当前数据库任务信息
     */
    private void changeState(CoTaskManageEditVo coTaskManageEditVo, CoTaskManage oldTaskManage, SecurityUserInfo user) {
        //查询状态流转记录
        List<CoTaskStateLog> stateLogs = coTaskStateLogService.list(new LambdaQueryWrapper<CoTaskStateLog>()
                .eq(CoTaskStateLog::getTaskId, coTaskManageEditVo.getTaskId())
                .orderByDesc(CoTaskStateLog::getStartTime));
        // 保存状态流转记录
        if (!coTaskManageEditVo.getState().equals(oldTaskManage.getState())) {
            // 更新上一个状态
            CoTaskStateLog parentTaskStateLog = stateLogs.get(0);
            parentTaskStateLog.setEndTime(coTaskManageEditVo.getUpdateTime());
            coTaskStateLogService.updateTaskStateLog(parentTaskStateLog);
            // 新增新的状态
            CoTaskStateLog coTaskStateLog = new CoTaskStateLog();
            coTaskStateLog.setTaskId(coTaskManageEditVo.getTaskId());
            coTaskStateLog.setTaskState(coTaskManageEditVo.getState());
            coTaskStateLog.setCreateBy(user.getUserId());
            coTaskStateLog.setStartTime(coTaskManageEditVo.getUpdateTime());
            coTaskStateLog.setParentId(parentTaskStateLog.getId());
            coTaskStateLog.setOrgId(user.getOrgId());
            coTaskStateLog.setTenantId(user.getTenantId());
            coTaskStateLogService.saveTaskStateLog(coTaskStateLog);
            //增加状态流转记录
            Map<String, String> taskStateMap = DictUtils.selectDictByType(DictDataEnum.TASK_STATE.getDictType());
            String content = StrFormatter.format(i18nConverter.convertConstant(TaskConstants.TASK_STATE_CHANGE, UserLocaleContextHolder.getLocale()), user.getRealName(),
                    taskStateMap.get(String.valueOf(oldTaskManage.getState())),
                    taskStateMap.get(String.valueOf(coTaskManageEditVo.getState())));
            I18nParam contentI18n = getTaskCommentStatusContent(user.getRealName(), oldTaskManage.getState(), coTaskManageEditVo.getState());
            addComment(coTaskManageEditVo.getTaskId(), content, contentI18n, user);
            CoTaskManage coTaskManage = new CoTaskManage();
            coTaskManage.setTaskId(coTaskManageEditVo.getTaskId());
            coTaskManage.setState(coTaskManageEditVo.getState());
            coTaskManage.setActualEndTime(coTaskManageEditVo.getActualEndTime());
            setActualTimeByState(coTaskManage, oldTaskManage, oldTaskManage.getUpdateTime(), stateLogs, user);
            this.updateById(coTaskManage);
        }
    }

    /**
     * 计算工时
     *
     * @param actualStartTime 实际开始时间
     * @param actualEndTime   实际结束时间
     * @param stateLogs       状态流转记录
     * @param user            用户信息
     * @return double
     */
    private double calculateActualWorkHour(Date actualStartTime, Date actualEndTime, List<CoTaskStateLog> stateLogs,
                                           SecurityUserInfo user) {
        //工时计算逻辑：实际完成 - 实际开始 - Σ（已暂停时间段）- Σ（周末）- 节假日(节假日以中国为准)
        //计算总工时
        CoWorkTime coWorkTime = coWorkTimeService.getWorkTimeByOrgId(user.getOrgId());
        if (Objects.isNull(coWorkTime)) {
            throw new ServiceException(CoErrorCode.WORK_TIME_NOT_EXIST);
        }
        double allWorkHours = calculateWorkHours(actualStartTime, actualEndTime, coWorkTime);
        //暂停工时
        double pauseTotalWorkHours = calculatePauseTime(stateLogs, coWorkTime);
        //计算出实际工时
        return convertToHalfHours(allWorkHours - pauseTotalWorkHours);
    }

    /**
     * 计算暂停工时
     *
     * @param stateLogs  状态流转记录
     * @param coWorkTime 工作时间设置
     * @return double
     */
    public double calculatePauseTime(List<CoTaskStateLog> stateLogs, CoWorkTime coWorkTime) {
        double pauseOrCancelWorkHours = 0.0;
        for (CoTaskStateLog stateLog : stateLogs) {
            if (stateLog.getTaskState().equals(TaskStateEnum.PAUSED.getValue())) {
                Date pauseStartTime = stateLog.getStartTime();
                Date pauseEndTime = stateLog.getEndTime();
                pauseOrCancelWorkHours += calculateWorkHours(pauseStartTime, pauseEndTime, coWorkTime);
            }
        }
        return pauseOrCancelWorkHours;
    }

    /**
     * 任务编辑接口
     *
     * @param coTaskManageEditVo 任务编辑对象
     * @return 任务编辑对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CoTaskManageEditVo> update(CoTaskManageEditVo coTaskManageEditVo) {
        //任务的校验逻辑
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskManage coTaskManageOld = this.getById(coTaskManageEditVo.getTaskId());
        if (Objects.isNull(coTaskManageOld)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        BaseResult<CoTaskManageEditVo> baseResult = checkTaskData(coTaskManageEditVo);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 执行修改操作
        CoTaskManage coTaskManage = doUpdate(coTaskManageEditVo, user);
        // 执行状态变更
        changeState(coTaskManageEditVo, coTaskManageOld, user);
        // 执行逾期提醒
        updateExpiredRemind(coTaskManage, coTaskManageOld);
        return BaseResult.ofSuccess();
    }

    /**
     * 执行修改操作
     *
     * @param coTaskManageEditVo 任务编辑对象
     * @param user               用户信息
     * @return 任务编辑对象
     */
    private CoTaskManage doUpdate(CoTaskManageEditVo coTaskManageEditVo, SecurityUserInfo user) {
        //保存任务基本信息
        CoTaskManage coTaskManage = new CoTaskManage();
        BeanUtil.copyProperties(coTaskManageEditVo, coTaskManage);
        baseMapper.updateById(coTaskManage);
        coTaskManageEditVo.setUpdateTime(coTaskManage.getUpdateTime());
        List<CoTaskParticipant> newTaskParticipants = coTaskManageEditVo.getTaskParticipants();
        // 原来的参与人
        List<CoTaskParticipant> oldTaskParticipants = taskParticipantService
                .selectListByTaskIds(List.of(coTaskManageEditVo.getTaskId()), ParticipantTypeEnum.ALL.getValue(), user.getOrgId());
        if (CollUtil.isNotEmpty(oldTaskParticipants)) {
            // 将read赋值给新的参与人
            Map<String, CoTaskParticipant> oldTaskParticipantsMap = oldTaskParticipants.stream()
                    .collect(Collectors.toMap(p -> p.getType() + "_" + p.getUserId(), p -> p, (p1, p2) -> p1));
            for (CoTaskParticipant newTaskParticipant : newTaskParticipants) {
                String key = newTaskParticipant.getType() + "_" + newTaskParticipant.getUserId();
                if (oldTaskParticipantsMap.containsKey(key)) {
                    CoTaskParticipant oldParticipant = oldTaskParticipantsMap.get(key);
                    newTaskParticipant.setIsRead(oldParticipant.getIsRead());
                }
            }
            // 删除原来的参与人
            taskParticipantService.getBaseMapper().deleteByIds(oldTaskParticipants.stream().map(CoTaskParticipant::getId).toList());
        }
        // 保存参与人
        taskParticipantService.saveParticipant(newTaskParticipants, coTaskManageEditVo.getTaskId(), user);
        // 保存文件关联关系
        if (ObjectUtil.isNotNull(coTaskManageEditVo.getFileReq())) {
            List<BizFileReq> fileReqList = coTaskManageEditVo.getFileReq();
            for (BizFileReq fileReq : fileReqList) {
                fileReq.setObjId(coTaskManage.getTaskId());
            }
            sysFileService.updateFileRelated(fileReqList, coTaskManageEditVo.getTaskId());
        }
        //删除关联标签
        tagReferenceService.deleteTagByTaskIds(Lists.newArrayList(coTaskManageEditVo.getTaskId()), user.getOrgId());
        // 保存关联标签
        tagReferenceService.buildAndSaveAll(coTaskManageEditVo.getTaskTags(), coTaskManageEditVo.getTaskId(), user);
        return coTaskManage;
    }

    /**
     * 任务删除接口
     *
     * @param deleteVo 任务id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(CoTaskDeleteVo deleteVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> taskIds = deleteVo.getTaskIds();
        if (CollUtil.isEmpty(taskIds) || Objects.isNull(deleteVo.getType())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long orgId = user.getOrgId();
        List<CoTaskParticipant> coTaskParticipants = taskParticipantService.selectListByTaskIds(taskIds,
                ParticipantTypeEnum.MAIN.getValue(), orgId);
        List<CoTaskManage> coTaskManages = baseMapper.selectList(new LambdaQueryWrapper<CoTaskManage>()
                .in(CoTaskManage::getTaskId, taskIds)
                .eq(CoTaskManage::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(CoTaskManage::getOrgId, orgId));
        List<Long> allUserIds = new ArrayList<>();
        List<Long> participantUserIds = coTaskParticipants.stream().map(CoTaskParticipant::getTaskId).toList();
        List<Long> createUserIds = coTaskManages.stream().map(CoTaskManage::getCreateBy).toList();
        allUserIds.addAll(participantUserIds);
        allUserIds.addAll(createUserIds);
        //存储创建人和负责人信息,如果删除的负责人和创建人均不相同认为权限不够
        boolean anyMatch = allUserIds.stream().anyMatch(userId -> userId.equals(user.getUserId()));
        // 删除权限只在创建人、负责人和总经理权限
        if (!user.isOrgGeneralManager() && !anyMatch) {
            return BaseResult.ofFail(CoErrorCode.NOT_PERMISSION_DELETE);
        }
        // 删除任务关联标签
        tagReferenceService.deleteTagByTaskIds(taskIds, orgId);
        // 删除任务状态记录表
        coTaskStateLogService.deleteByTaskIds(taskIds, orgId);
        // 删除任务评论和动态
        coTaskCommentService.deleteByTaskIds(taskIds);
        // 删除任务附件关系表信息
        sysFileService.deleteFileByObjIds(taskIds);
        // 删除任务与会议/计划关联
        collaborativeOfficeService.deleteBatchByObjectIdAndType(taskIds, CoRelationTypeEnum.TASK.getVal());
        // 删除类型 0：仅删除当前任务 1：删除当前任务及所有子任务
        if (deleteVo.getType().equals(NumberConstants.ZERO)) {
            // 删除任务逾期提醒
            xxlJobInfoService.deleteXxlJobAndRelation(taskIds);
            // 删除参与人关联
            taskParticipantService.deleteByTaskIds(taskIds, orgId);
            // 清空所有的子任务的父id
            baseMapper.updateSubTaskParentIds(taskIds, orgId);
            // 删除当前任务
            baseMapper.removeTaskDatas(taskIds);
        } else {
            // 获取当前任务及子任务
            List<CoTaskManage> taskAndSub = baseMapper.getTaskAndSubByTaskIds(taskIds, orgId);
            List<Long> allTaskIds = taskAndSub.stream().map(CoTaskManage::getTaskId).toList();
            // 删除任务逾期提醒
            xxlJobInfoService.deleteXxlJobAndRelation(allTaskIds);
            // 删除所有子任务的参与人关联包含自身
            baseMapper.deleteAllSubTaskParticipant(taskIds, orgId);
            // 删除所有子任务包含自身
            baseMapper.deleteAllSubTasks(taskIds, orgId);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 下发参与人
     *
     * @param taskId 任务id
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> issue(Long taskId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskManage task = baseMapper.selectById(taskId);
        if (Objects.isNull(task)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        Long orgId = user.getOrgId();
        // 查询任务参与人
        List<CoTaskParticipant> coTaskParticipants = taskParticipantService.selectListByTaskIds(Lists.newArrayList(taskId),
                ParticipantTypeEnum.ALL.getValue(), orgId);
        if (CollUtil.isEmpty(coTaskParticipants)) {
            return BaseResult.ofFail(CoErrorCode.TASK_JOIN_NOT_EXIST);
        }
        doIssueTask(task, coTaskParticipants, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 查询可选择的父任务列表
     *
     * @param req 查询参数
     * @return 任务列表
     */
    public BaseResult<Page<CoTaskManagePageRespVo>> parentTaskPage(CoTaskManagePageReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(req, user);
        Page<CoTaskManagePageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<CoTaskManagePageRespVo> result = baseMapper.parentTaskPage(req, page);
        List<CoTaskManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handlePageMainNames(records, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 填充其他数据
     *
     * @param records 列表数据
     * @param user    用户
     */
    private void handleData(List<CoTaskManagePageRespVo> records, SecurityUserInfo user) {
        Long currentUserId = user.getUserId();
        Long orgId = user.getOrgId();
        List<Long> taskIds = records.stream().map(CoTaskManagePageRespVo::getTaskId).toList();
        // 标签
        List<CoTaskTagReferenceVo> coTaskTags = coTaskTagService.getTagByTaskIds(taskIds);
        Map<Long, List<CoTaskTagReferenceVo>> tagMap = coTaskTags.stream().collect(Collectors.groupingBy(CoTaskTagReferenceVo::getTaskId));
        // 参与人
        List<CoTaskParticipant> coTaskParticipants = taskParticipantService.selectListByTaskIds(taskIds, ParticipantTypeEnum.ALL.getValue(), orgId);
        Map<Long, Map<Integer, List<CoTaskParticipant>>> allParticipantsMap = coTaskParticipants.stream()
                .collect(Collectors.groupingBy(CoTaskParticipant::getTaskId, Collectors.groupingBy(CoTaskParticipant::getType)));
        // 是否包含子任务
        List<Long> hasSubTaskIds = baseMapper.existSubTaskByParentTaskId(taskIds, orgId);
        for (CoTaskManagePageRespVo record : records) {
            Long taskId = record.getTaskId();
            record.setHasSubTask(hasSubTaskIds.contains(taskId));
            //任务类型
            if (tagMap.containsKey(taskId)) {
                record.setTaskTags(tagMap.get(taskId));
            }
            Boolean isRead = record.getIsRead();
            // 参与人
            if (allParticipantsMap.containsKey(taskId)) {
                Map<Integer, List<CoTaskParticipant>> participantMap = allParticipantsMap.get(taskId);
                // 负责人
                List<CoTaskParticipant> mainParticipants = participantMap.get(ParticipantTypeEnum.MAIN.getValue());
                Long mainUserId = mainParticipants.get(0).getUserId();
                record.setMainName(mainParticipants.get(0).getUserName());
                record.setMainId(mainUserId);
                if (currentUserId.equals(mainUserId)) {
                    isRead = mainParticipants.get(0).getIsRead();
                }
                // 参与人
                List<CoTaskParticipant> joinParticipants = participantMap.get(ParticipantTypeEnum.JOIN.getValue());
                if (CollUtil.isNotEmpty(joinParticipants)) {
                    List<String> userNames = joinParticipants.stream().map(CoTaskParticipant::getUserName).toList();
                    record.setJoinName(userNames);
                    List<CoTaskParticipant> currentParticipant = joinParticipants.stream().filter(p -> currentUserId.equals(p.getUserId())).toList();
                    if (Objects.isNull(isRead) && CollUtil.isNotEmpty(currentParticipant)) {
                        isRead = currentParticipant.get(0).getIsRead();
                    }
                }
                // 抄送人
                List<CoTaskParticipant> remindParticipants = participantMap.get(ParticipantTypeEnum.REMIND.getValue());
                if (CollUtil.isNotEmpty(remindParticipants)) {
                    List<String> userNames = remindParticipants.stream().map(CoTaskParticipant::getUserName).toList();
                    record.setRemindName(userNames);
                    List<CoTaskParticipant> currentParticipant = remindParticipants.stream().filter(p -> currentUserId.equals(p.getUserId())).toList();
                    if (Objects.isNull(isRead) && CollUtil.isNotEmpty(currentParticipant)) {
                        isRead = currentParticipant.get(0).getIsRead();
                    }
                }
                if (!record.getCreateBy().equals(currentUserId)) {
                    record.setIsRead(isRead);
                }
            }
        }
    }

    /**
     * 任务列表分页查询
     *
     * @param pageReqVo 分页查询接口
     * @return 任务数据
     */
    public Page<CoTaskManagePageRespVo> getCoTaskManagePageRespVoPage(CoTaskManagePageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        Page<CoTaskManagePageRespVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        Page<CoTaskManagePageRespVo> result = baseMapper.page(page, pageReqVo);
        List<CoTaskManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handleData(records, user);
        }
        return result;
    }

    /**
     * 查询可选择的子任务列表
     *
     * @param req 查询参数
     * @return 子任务数据
     */
    public BaseResult<Page<CoTaskManagePageRespVo>> subTaskPage(CoTaskManagePageReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(req, user);
        req.setCategory(0);
        Page<CoTaskManagePageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<CoTaskManagePageRespVo> result = baseMapper.subTaskPage(req, page);
        List<CoTaskManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handlePageMainNames(records, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 填充负责人名称
     *
     * @param taskManagePageRespVos 任务列表
     * @param orgId                 组织id
     */
    public void handlePageMainNames(List<CoTaskManagePageRespVo> taskManagePageRespVos, Long orgId) {
        List<Long> taskIds = taskManagePageRespVos.stream().map(CoTaskManagePageRespVo::getTaskId).toList();
        List<CoTaskParticipant> taskParticipants = taskParticipantService.selectListByTaskIds(taskIds, ParticipantTypeEnum.MAIN.getValue(), orgId);
        Map<Long, List<CoTaskParticipant>> taskParticipantsMap = taskParticipants.stream().collect(Collectors.groupingBy(CoTaskParticipant::getTaskId));
        for (CoTaskManagePageRespVo taskManagePageRespVo : taskManagePageRespVos) {
            if (taskParticipantsMap.containsKey(taskManagePageRespVo.getTaskId())) {
                List<CoTaskParticipant> coTaskParticipants = taskParticipantsMap.get(taskManagePageRespVo.getTaskId());
                taskManagePageRespVo.setMainName(coTaskParticipants.get(0).getUserName());
            }
        }
    }

    public BaseResult<List<CoTaskManagePageRespVo>> relatedTask(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        if (CollUtil.isEmpty(relationIds)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        if (CollUtil.isNotEmpty(reqVo.getStates())) {
            pageReqVo.setStates(reqVo.getStates());
        }
        if (CollUtil.isNotEmpty(reqVo.getPriorityLevelIds())) {
            pageReqVo.setPriorityLevelIds(reqVo.getPriorityLevelIds());
        }
        if (CollUtil.isNotEmpty(reqVo.getMainIds())) {
            pageReqVo.setMains(reqVo.getMainIds());
        }
        pageReqVo.setTaskIds(Lists.newArrayList(relationIds));

        List<CoTaskManagePageRespVo> result = baseMapper.relatedList(pageReqVo);
        if (CollUtil.isNotEmpty(result)) {
            handlePageMainNames(result, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<DownListVo>> relatedTaskMainFunnel(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        if (CollUtil.isEmpty(relationIds)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        pageReqVo.setTaskIds(Lists.newArrayList(relationIds));
        List<DownListVo> result = baseMapper.relatedTaskMainFunnel(pageReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询任务动态评论信息
     *
     * @param taskId
     * @return {@link BaseResult }<{@link List }<{@link CoTaskComment }>>
     */
    public BaseResult<List<CoTaskComment>> getCommentByTaskId(Long taskId) {
        List<CoTaskComment> result = coTaskCommentService.list(new LambdaQueryWrapper<CoTaskComment>()
                .eq(CoTaskComment::getTaskId, taskId)
                .orderByDesc(CoTaskComment::getCreateTime));
        i18nConverter.convertData(result, CoTaskComment::getContentI18n,
                CoTaskComment::setContent, UserLocaleContextHolder.getLocale().getLanguage());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 任务动态评论信息新增
     *
     * @param commentVo
     * @return {@link BaseResult }<{@link Long }>
     */
    public BaseResult<Long> commentInsert(CoTaskCommentVo commentVo) {
        //保存动态评论信息
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskComment comment = new CoTaskComment();
        BeanUtils.copyProperties(commentVo, comment);
        comment.setId(IdWorker.getId());
        comment.setCreateBy(user.getUserId());
        comment.setCreateTime(new Date());
        comment.setTenantId(user.getTenantId());
        coTaskCommentService.save(comment);
        //保存动态评论关联人员信息
        List<Long> userIds = commentVo.getUserIds();
        List<CoTaskCommentUser> coTaskCommentUsers = new ArrayList<>();
        for (Long userId : userIds) {
            CoTaskCommentUser commentUser = new CoTaskCommentUser();
            commentUser.setCommentId(comment.getId());
            commentUser.setUserId(userId);
            commentUser.setCreateBy(user.getUserId());
            commentUser.setCreateTime(new Date());
            commentUser.setTenantId(user.getTenantId());
            coTaskCommentUsers.add(commentUser);
        }
        coTaskCommentUserService.saveAll(coTaskCommentUsers);
        return BaseResult.ofSuccess(comment.getId());
    }

    /**
     * 删除评论信息
     *
     * @param id 评论id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> commentDelete(Long id) {
        //校验删除评论是否有权限
        CoTaskComment comment = coTaskCommentService.getById(id);
        if (!comment.getCreateBy().equals(SecurityUtil.getUser().getUserId())) {
            throw new ServiceException(CoErrorCode.E71704);
        }
        List<CoTaskComment> allChildrenData = getAllChildren(id);
        allChildrenData.add(comment);
        coTaskCommentService.removeBatchByIds(allChildrenData);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取所有子评论信息
     *
     * @param parentId 父任务id
     * @return 任务评论
     */
    public List<CoTaskComment> getAllChildren(Long parentId) {
        List<CoTaskComment> children = coTaskCommentService.list(new LambdaQueryWrapper<CoTaskComment>().eq(CoTaskComment::getParentId, parentId));
        List<CoTaskComment> allChildren = new ArrayList<>();
        for (CoTaskComment child : children) {
            allChildren.add(child);
            allChildren.addAll(getAllChildren(child.getId()));
        }
        return allChildren;
    }

    /**
     * 查询任务子任务信息
     *
     * @param reqVo 请求参数
     * @return {@link BaseResult }<{@link List }<{@link CoTaskManageVo }>>
     */
    public BaseResult<List<CoTaskManagePageRespVo>> getSubTaskByTaskId(CoTaskManageListReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        List<CoTaskManagePageRespVo> pageRespVos = baseMapper.selectFirstSubTask(reqVo);
        if (CollUtil.isNotEmpty(pageRespVos)) {
            handlePageMainNames(pageRespVos, user.getOrgId());
        }
        return BaseResult.ofSuccess(pageRespVos);
    }

    /**
     * 绑定父任务
     *
     * @param taskId   任务id
     * @param parentId 父任务id
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> parentTaskBind(Long taskId, Long parentId) {
        //任务校验
        CoTaskManage coTaskManage = this.getById(taskId);
        if (Objects.isNull(coTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        CoTaskManage coSubTaskManage = this.getById(parentId);
        if (Objects.isNull(coSubTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.PARENT_TASK_NOT_EXIST);
        }
        BaseResult<Object> baseResult = checkParentTask(taskId, parentId, coTaskManage.getOrgId());
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        //绑定子任务
        this.update(new LambdaUpdateWrapper<CoTaskManage>()
                .set(CoTaskManage::getParentTaskId, parentId)
                .eq(CoTaskManage::getTaskId, taskId));
        // 更新父任务子任务数量
        baseMapper.incrSubOneTaskCount(parentId);
        return BaseResult.ofSuccess();
    }

    /**
     * 检查父任务是否为该任务的子任务
     *
     * @param taskId   任务id
     * @param parentId 父任务id
     * @param orgId    组织id
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkParentTask(Long taskId, Long parentId, Long orgId) {
        if (baseMapper.checkParentTask(taskId, parentId, orgId) > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(CoErrorCode.SUB_TASK_NOT_BIND_PARENT_TASK);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 解绑父任务
     *
     * @param taskId   任务id
     * @param parentId 父任务id
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> parentTaskUnBind(Long taskId, Long parentId) {
        //任务校验
        CoTaskManage coTaskManage = this.getById(taskId);
        if (Objects.isNull(coTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        CoTaskManage coSubTaskManage = this.getById(parentId);
        if (Objects.isNull(coSubTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.PARENT_TASK_NOT_EXIST);
        }
        // 限定当前父任务，避免错误请求解除其他父子关系并产生错误提醒。
        boolean unbound = this.update(new LambdaUpdateWrapper<CoTaskManage>()
                .set(CoTaskManage::getParentTaskId, null)
                .eq(CoTaskManage::getTaskId, taskId)
                .eq(CoTaskManage::getParentTaskId, parentId));
        if (!unbound) {
            return BaseResult.ofSuccess();
        }
        // 更新父任务子任务数量
        baseMapper.decrSubOneTaskCount(parentId);
        collaborativeOfficeService.publishUnbindEvent(taskId, CoRelationTypeEnum.TASK.getVal(), parentId,
                CoRelationTypeEnum.TASK.getVal());
        return BaseResult.ofSuccess();
    }

    /**
     * 子任务绑定
     *
     * @param taskId    任务id
     * @param subTaskId 子任务id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> subTaskBind(Long taskId, Long subTaskId) {
        //任务校验
        CoTaskManage coTaskManage = this.getById(taskId);
        if (Objects.isNull(coTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        CoTaskManage coSubTaskManage = this.getById(subTaskId);
        if (Objects.isNull(coSubTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.SUB_TASK_NOT_EXIST);
        }
        BaseResult<Object> baseResult = checkSubTask(taskId, subTaskId, coTaskManage.getOrgId());
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        //绑定子任务
        this.update(new LambdaUpdateWrapper<CoTaskManage>()
                .set(CoTaskManage::getParentTaskId, taskId)
                .eq(CoTaskManage::getTaskId, subTaskId));
        baseMapper.incrSubOneTaskCount(taskId);
        return BaseResult.ofSuccess();
    }

    /**
     * 检查子任务是否为该任务的父任务
     *
     * @param taskId    任务id
     * @param subTaskId 子任务id
     * @param orgId     组织id
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkSubTask(Long taskId, Long subTaskId, Long orgId) {
        if (baseMapper.checkSubTask(taskId, subTaskId, orgId) > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(CoErrorCode.PARENT_TASK_NOT_BIND_SUB_TASK);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 子任务解绑
     *
     * @param taskId    任务id
     * @param subTaskId 子任务id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> subTaskUnBind(Long taskId, Long subTaskId) {
        //任务校验
        CoTaskManage coTaskManage = this.getById(taskId);
        if (Objects.isNull(coTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        CoTaskManage coSubTaskManage = this.getById(subTaskId);
        if (Objects.isNull(coSubTaskManage)) {
            return BaseResult.ofFail(CoErrorCode.SUB_TASK_NOT_EXIST);
        }
        // 限定当前父任务，避免错误请求解除其他父子关系并产生错误提醒。
        boolean unbound = this.update(new LambdaUpdateWrapper<CoTaskManage>()
                .set(CoTaskManage::getParentTaskId, null)
                .eq(CoTaskManage::getTaskId, subTaskId)
                .eq(CoTaskManage::getParentTaskId, taskId));
        if (!unbound) {
            return BaseResult.ofSuccess();
        }
        baseMapper.decrSubOneTaskCount(taskId);
        // 父任务为发起对象、子任务为被解绑对象，监听器据此通知子任务负责人。
        collaborativeOfficeService.publishUnbindEvent(taskId, CoRelationTypeEnum.TASK.getVal(), subTaskId,
                CoRelationTypeEnum.TASK.getVal());
        return BaseResult.ofSuccess();
    }

    /**
     * 获取任务漏斗数据
     *
     * @param pageReqVo 查询参数
     * @return 漏斗数据
     */
    public BaseResult<CoTaskManageFunnelRespVo> funnel(CoTaskManagePageReqVo pageReqVo) {
        CoTaskManageFunnelRespVo result = new CoTaskManageFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        // 查询所有的参与人
        List<CoTaskParticipant> participants = baseMapper.taskParticipantFunnel(pageReqVo);
        Set<String> joinNames = new HashSet<>();
        Set<String> remindNames = new HashSet<>();
        if (CollUtil.isNotEmpty(participants)) {
            Set<String> mainNames = new HashSet<>();
            Map<Integer, List<CoTaskParticipant>> participantMap = participants.stream()
                    .collect(Collectors.groupingBy(CoTaskParticipant::getType));
            for (Map.Entry<Integer, List<CoTaskParticipant>> entry : participantMap.entrySet()) {
                if (entry.getKey().equals(ParticipantTypeEnum.MAIN.getValue())) {
                    mainNames = entry.getValue().stream().map(CoTaskParticipant::getUserName).collect(Collectors.toSet());
                } else if (entry.getKey().equals(ParticipantTypeEnum.JOIN.getValue())) {
                    joinNames = entry.getValue().stream().map(CoTaskParticipant::getUserName).collect(Collectors.toSet());
                } else if (entry.getKey().equals(ParticipantTypeEnum.REMIND.getValue())) {
                    remindNames = entry.getValue().stream().map(CoTaskParticipant::getUserName).collect(Collectors.toSet());
                }
            }
            //添加空值给漏斗过滤
            result.setMainFunnel(CollUtil.isEmpty(mainNames) ? Collections.emptyList() : new ArrayList<>(mainNames));
            pageReqVo.setPersonType(ParticipantTypeEnum.JOIN.getValue());
        }
        Integer count = baseMapper.noPartPerson(pageReqVo);
        String element = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (count > 0) {
            result.setJoinFunnel(HuakeCollUtil.addFirst(new ArrayList<>(joinNames), element));
        } else {
            result.setJoinFunnel(new ArrayList<>(joinNames));
        }
        pageReqVo.setPersonType(ParticipantTypeEnum.REMIND.getValue());
        count = baseMapper.noPartPerson(pageReqVo);
        if (count > 0) {
            result.setRemindFunnel(HuakeCollUtil.addFirst(new ArrayList<>(remindNames), element));
        } else {
            result.setRemindFunnel(new ArrayList<>(remindNames));
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 标签漏斗
     *
     * @param pageReqVo 查询参数
     * @return {@link BaseResult }<{@link CoTaskManageFunnelRespVo }>
     */
    public BaseResult<CoTaskManageFunnelRespVo> tagFunnel(CoTaskManagePageReqVo pageReqVo) {
        CoTaskManageFunnelRespVo result = new CoTaskManageFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        handlePageReqVo(pageReqVo, user);
        List<String> tagsName = baseMapper.tagFunnel(pageReqVo);
        if (CollUtil.isNotEmpty(tagsName)) {
            // 找到tagName为空的元素并交换到首位
            for (int i = 0; i < tagsName.size(); i++) {
                if (CommonConstants.EMPTY_NAME.equals(tagsName.get(i))) {
                    String nullI18nText = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
                    tagsName.set(i, nullI18nText);
                    Collections.swap(tagsName, 0, i);
                    break;
                }
            }
        }
        result.setTagFunnel(tagsName);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<CoTaskManagePageRespVo>> unrelatedTask(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        Page<CoTaskManagePageRespVo> pageRespVoPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        CoTaskManagePageReqVo pageReqVo = new CoTaskManagePageReqVo();
        handlePageReqVo(pageReqVo, user);
        pageReqVo.setCategory(0);
        if (StrUtil.isNotEmpty(reqVo.getKeyword())) {
            pageReqVo.setKeyword(reqVo.getKeyword());
        }
        if (CollUtil.isNotEmpty(relationIds)) {
            pageReqVo.setExcludeTaskIds(Lists.newArrayList(relationIds));
        }
        if (CollUtil.isEmpty(reqVo.getStates())) {
            pageReqVo.setStates(TaskStateEnum.NORMAL_TASK_LIST);
        }
        Page<CoTaskManagePageRespVo> result = baseMapper.unrelatedPage(pageRespVoPage, pageReqVo);
        List<CoTaskManagePageRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            handlePageMainNames(records, user.getOrgId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 下发参与人
     * is_issue=false如果未下发，直接下发
     * is_issue=true如果已下发，则查询一级子任务中的 source = 1的，将这些子任务的负责人与当前任务的参与人比较
     * 当前任务参与人在子任务负责人中没有的，给这些参与人下发
     * 当前任务参与人在子任务中有的，无任何变更
     *
     * @param coTaskManage     任务对象
     * @param taskParticipants 任务参与人员
     * @param user             登录用户
     */
    private void doIssueTask(CoTaskManage coTaskManage, List<CoTaskParticipant> taskParticipants, SecurityUserInfo user) {
        Long taskId = coTaskManage.getTaskId();
        // 负责人
        List<Long> mainIds = taskParticipants.stream()
                .filter(t -> ParticipantTypeEnum.MAIN.getValue().equals(t.getType()))
                .map(CoTaskParticipant::getUserId).toList();
        // 参与人
        List<Long> joinIds = taskParticipants.stream()
                .filter(t -> ParticipantTypeEnum.JOIN.getValue().equals(t.getType()))
                .map(CoTaskParticipant::getUserId).toList();
        Set<Long> addUserIds = new HashSet<>();
        // 已下发
        if (coTaskManage.getIssue()) {
            // 查询一级子任务中来源为下发生成的
            List<CoTaskParticipant> subTaskMains = baseMapper.getSubTaskMains(taskId, user.getOrgId());
            List<Long> subTaskMainIds = subTaskMains.stream().map(CoTaskParticipant::getUserId).toList();
            // 当前任务参与人在子任务负责人中没有的，给这些参与人下发
            Set<Long> addIds = joinIds.stream().filter(t -> !mainIds.contains(t) && !subTaskMainIds.contains(t)).collect(Collectors.toSet());
            addUserIds.addAll(addIds);
        } else {
            Set<Long> addIds = joinIds.stream().filter(t -> !mainIds.contains(t)).collect(Collectors.toSet());
            addUserIds.addAll(addIds);
        }
        // 组装下发数据
        Date now = new Date();
        List<CoTaskManage> saveSnapshotList = new ArrayList<>();
        List<CoTaskParticipant> participants = new ArrayList<>();
        List<CoTaskTagReference> coTaskTagReferences = new ArrayList<>();
        List<CoTaskTagReferenceVo> tagReferenceVos = coTaskTagService.getTagByTaskIds(Lists.newArrayList(taskId));
        List<CoTaskComment> taskComments = new ArrayList<>();
        List<CoTaskStateLog> taskStateLogs = new ArrayList<>();
        if (CollUtil.isNotEmpty(addUserIds)) {
            for (Long addUserId : addUserIds) {
                //新增一条记录数据
                CoTaskManage snapshot = buildTaskManage(coTaskManage, now);
                long newTaskId = snapshot.getTaskId();
                // 是否可更新
                checkIsUpdate(snapshot, user.getUserId(), addUserId);
                saveSnapshotList.add(snapshot);
                // 参与人处理
                CoTaskParticipant coTaskParticipant = new CoTaskParticipant();
                coTaskParticipant.setId(IdWorker.getId());
                coTaskParticipant.setTaskId(newTaskId);
                coTaskParticipant.setUserId(addUserId);
                coTaskParticipant.setIsRead(false);
                coTaskParticipant.setType(ParticipantTypeEnum.MAIN.getValue());
                coTaskParticipant.setOrgId(user.getOrgId());
                coTaskParticipant.setTenantId(user.getTenantId());
                participants.add(coTaskParticipant);
                // 标签
                if (CollUtil.isNotEmpty(tagReferenceVos)) {
                    coTaskTagReferences.addAll(tagReferenceVos.stream().map(t -> {
                        CoTaskTagReference coTaskTagReference = new CoTaskTagReference();
                        coTaskTagReference.setId(IdWorker.getId());
                        coTaskTagReference.setTaskId(snapshot.getTaskId());
                        coTaskTagReference.setTagId(t.getTagId());
                        coTaskTagReference.setOrgId(user.getOrgId());
                        coTaskTagReference.setTenantId(user.getTenantId());
                        return coTaskTagReference;
                    }).toList());
                }
                // 状态变更
                CoTaskStateLog coTaskStateLog = new CoTaskStateLog();
                coTaskStateLog.setId(IdWorker.getId());
                coTaskStateLog.setTaskId(newTaskId);
                coTaskStateLog.setTaskState(TaskStateEnum.PENDING.getValue());
                coTaskStateLog.setCreateBy(user.getCreateBy());
                coTaskStateLog.setStartTime(now);
                coTaskStateLog.setOrgId(user.getOrgId());
                coTaskStateLog.setTenantId(user.getTenantId());
                taskStateLogs.add(coTaskStateLog);
                // 动态
                CoTaskComment createComment = new CoTaskComment();
                createComment.setId(IdWorker.getId());
                createComment.setTaskId(newTaskId);
                createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
                createComment.setContent(StrFormatter.format(i18nConverter.convertConstant(TaskConstants.FIRST_TASK_DYNAMIC, UserLocaleContextHolder.getLocale()), user.getRealName()));
                createComment.setContentI18n(getTaskCommentCreateContent(user.getRealName()));
                createComment.setCreateTime(now);
                createComment.setCreateBy(user.getCreateBy());
                createComment.setTenantId(user.getTenantId());
                createComment.setUserIds(Lists.newArrayList(user.getCreateBy()));
                taskComments.add(createComment);
            }
        }
        //批量保存新增数据
        if (CollUtil.isNotEmpty(saveSnapshotList)) {
            this.baseMapper.saveBatchSql(saveSnapshotList);
            // 发送新任务消息
            List<CoTaskParticipant> mainAndJoinParticipants = participants.stream()
                    .filter(t -> ParticipantTypeEnum.MAIN.getValue().equals(t.getType()) || ParticipantTypeEnum.JOIN.getValue().equals(t.getType()))
                    .collect(Collectors.toList());
            sendNewTaskMessage(saveSnapshotList, mainAndJoinParticipants);
            // 保存任务过期提醒任务
            saveTaskExpireJob(saveSnapshotList, now);
        }
        if (CollUtil.isNotEmpty(participants)) {
            taskParticipantService.getBaseMapper().saveBatchSql(participants);
        }
        if (CollUtil.isNotEmpty(coTaskTagReferences)) {
            tagReferenceService.saveAll(coTaskTagReferences);
        }
        if (CollUtil.isNotEmpty(taskStateLogs)) {
            coTaskStateLogService.saveBatch(taskStateLogs);
        }
        if (CollUtil.isNotEmpty(taskComments)) {
            this.insertComments(taskComments);
        }
        // 更新任务下发状态
        CoTaskManage updateTaskManage = new CoTaskManage();
        updateTaskManage.setTaskId(taskId);
        updateTaskManage.setIssue(true);
        this.updateById(updateTaskManage);
    }

    /**
     * 构建下发数据
     *
     * @param coTaskManage 任务管理对象
     * @param now          当前时间
     * @return {@link CoTaskManage }
     */
    public CoTaskManage buildTaskManage(CoTaskManage coTaskManage, Date now) {
        CoTaskManage snapshot = new CoTaskManage();
        BeanUtils.copyProperties(coTaskManage, snapshot);
        snapshot.setTaskId(IdWorker.getId());
        snapshot.setTaskCode(null);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.TASK_MANAGE, BizSourceBillTypeEnum.TASK,
                snapshot.getTaskId(), snapshot.getTaskCode(), coTaskManage.getOrgId(), coTaskManage.getTenantId());
        snapshot.setTaskCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        snapshot.setState(TaskStateEnum.PENDING.getValue());
        snapshot.setProgress(NumberConstants.ZERO);
        snapshot.setParentTaskId(coTaskManage.getTaskId());
        snapshot.setIssue(Boolean.FALSE);
        snapshot.setSource(TaskSourceEnum.ISSUE.getValue());
        snapshot.setSubTaskCount(NumberConstants.ZERO);
        snapshot.setTemplateId(coTaskManage.getTemplateId());
        snapshot.setActualStartTime(null);
        snapshot.setActualEndTime(null);
        snapshot.setActualWorkHour(null);
        snapshot.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        snapshot.setCreateTime(now);
        snapshot.setCreateBy(coTaskManage.getCreateBy());
        snapshot.setUpdateTime(now);
        snapshot.setUpdateBy(coTaskManage.getCreateBy());
        snapshot.setOrgId(coTaskManage.getOrgId());
        snapshot.setTenantId(coTaskManage.getTenantId());
        return snapshot;
    }

    /**
     * 校验是否可更新
     *
     * @param coTaskManage 校验对象
     * @param createUserId 创建人
     * @param mainUserId   负责人
     */
    public void checkIsUpdate(CoTaskManage coTaskManage, Long createUserId, Long mainUserId) {
        // 如果创建人与当前负责人一致，则可以更新
        if (createUserId.equals(mainUserId)) {
            coTaskManage.setPlanBeginTimeUpdate(true);
            coTaskManage.setPlanEndTimeUpdate(true);
            coTaskManage.setExpectedTimeUpdate(true);
            coTaskManage.setPlanWorkHourUpdate(true);
        }
        // 如果没有设置计划开始时间，则设置可更新
        if (Objects.isNull(coTaskManage.getPlanBeginTime())) {
            coTaskManage.setPlanBeginTimeUpdate(true);
        }
        if (Objects.isNull(coTaskManage.getPlanEndTime())) {
            coTaskManage.setPlanEndTimeUpdate(true);
        }
        if (Objects.isNull(coTaskManage.getExpectedTime())) {
            coTaskManage.setExpectedTimeUpdate(true);
        }
        if (Objects.isNull(coTaskManage.getPlanWorkHour())) {
            coTaskManage.setPlanWorkHourUpdate(true);
        }
    }

    /**
     * 分页查询任务维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    public List<CoWorkHourPageRespVo> workHourTaskStatistics(CoWorkHourReqVo req) {
        return baseMapper.workHourTaskStatistics(req);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<CoTaskManage> manages = this.list(new LambdaQueryWrapper<CoTaskManage>()
                .in(CoTaskManage::getTaskId, ids));
        for (CoTaskManage task : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(task.getTaskCode());
            model.setObjId(task.getTaskId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 任务状态变更
     *
     * @param taskId 任务id
     * @param state  是否启用
     * @return {@link BaseResult }<{@link Object }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> state(Long taskId, Integer state) {
        if (Objects.isNull(state) || !TaskStateEnum.checkValue(state)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        CoTaskManage task = this.getById(taskId);
        if (Objects.isNull(task)) {
            return BaseResult.ofFail(CoErrorCode.TASK_NOT_EXIST);
        }
        BaseResult<Object> baseResult = checkTaskState(task.getState(), state);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        Date now = new Date();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 更新上一个状态
        List<CoTaskStateLog> stateLogs = coTaskStateLogService.list(new LambdaQueryWrapper<CoTaskStateLog>()
                .eq(CoTaskStateLog::getTaskId, taskId)
                .orderByDesc(CoTaskStateLog::getStartTime));
        CoTaskStateLog parentTaskStateLog = stateLogs.get(0);
        parentTaskStateLog.setEndTime(now);
        coTaskStateLogService.updateTaskStateLog(parentTaskStateLog);
        // 新增新的状态
        CoTaskStateLog coTaskStateLog = new CoTaskStateLog();
        coTaskStateLog.setTaskId(taskId);
        coTaskStateLog.setTaskState(state);
        coTaskStateLog.setCreateBy(user.getUserId());
        coTaskStateLog.setStartTime(now);
        coTaskStateLog.setParentId(parentTaskStateLog.getId());
        coTaskStateLog.setOrgId(user.getOrgId());
        coTaskStateLog.setTenantId(user.getTenantId());
        coTaskStateLogService.saveTaskStateLog(coTaskStateLog);
        // 增加动态信息
        Map<String, String> taskStateMap = DictUtils.selectDictByType(DictDataEnum.TASK_STATE.getDictType());
        String content = StrFormatter.format(i18nConverter.convertConstant(TaskConstants.TASK_STATE_CHANGE, UserLocaleContextHolder.getLocale()), user.getRealName(),
                taskStateMap.get(String.valueOf(task.getState())),
                taskStateMap.get(String.valueOf(state)));
        I18nParam contentI18n = getTaskCommentStatusContent(user.getRealName(), task.getState(), state);
        addComment(taskId, content, contentI18n, user);
        // 修改任务
        CoTaskManage updateTaskManage = new CoTaskManage();
        updateTaskManage.setTaskId(taskId);
        updateTaskManage.setState(state);
        updateTaskManage.setUpdateTime(now);
        Integer taskProgress = getTaskProgress(state);
        if (Objects.nonNull(taskProgress)) {
            updateTaskManage.setProgress(taskProgress);
        }
        setActualTimeByState(updateTaskManage, task, now, stateLogs, user);
        this.updateById(updateTaskManage);
        // 更新任务是否已读
        List<CoTaskParticipant> coTaskParticipantList = taskParticipantService.lambdaQuery().eq(CoTaskParticipant::getTaskId, taskId).list();
        updateIsRead(task.getCreateBy(), user.getUserId(), coTaskParticipantList);
        //执行逾期提醒
        updateExpiredRemind(updateTaskManage, task);
        return BaseResult.ofSuccess();
    }

    public void handlePageReqVo(CoTaskManagePageReqVo pageReqVo, SecurityUserInfo user) {
        if (Objects.nonNull(pageReqVo.getEndTime())) {
            pageReqVo.setEndTime(DateUtil.endOfDay(pageReqVo.getEndTime()));
        }
        pageReqVo.setOrgId(user.getOrgId());
        pageReqVo.setCurrentUserId(user.getUserId());
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
        if (CollUtil.contains(pageReqVo.getJoinIds(), nullStr)) {
            pageReqVo.getJoinIds().add(CommonConstants.EMPTY_ID_STR);
        }
        if (CollUtil.contains(pageReqVo.getRemindIds(), nullStr)) {
            pageReqVo.getRemindIds().add(CommonConstants.EMPTY_ID_STR);
        }
        if (CollUtil.contains(pageReqVo.getTaskTags(), nullStr)) {
            pageReqVo.getTaskTags().add(CommonConstants.EMPTY_ID_STR);
        }
    }

    /**
     * 根据状态设置任务的实际和结束时间
     *
     * @param newTaskManage
     * @param oldTaskManage
     * @param now
     * @param stateLogs
     * @param user
     */
    public void setActualTimeByState(CoTaskManage newTaskManage, CoTaskManage oldTaskManage, Date now,
                                     List<CoTaskStateLog> stateLogs, SecurityUserInfo user) {
        Integer newState = newTaskManage.getState();
        Integer oldSate = oldTaskManage.getState();
        if (newState.equals(oldSate)) {
            return;
        }
        // 如果老状态为待处理且为空，设置任务实际开始时间
        if (Objects.isNull(oldTaskManage.getActualStartTime()) && oldSate.equals(TaskStateEnum.PENDING.getValue())) {
            newTaskManage.setActualStartTime(now);
        }
        // 如果老状态为已完成/已关闭，清空实际结束时间
        if (oldSate.equals(TaskStateEnum.FINISHED.getValue()) || oldSate.equals(TaskStateEnum.CLOSED.getValue())) {
            newTaskManage.setActualEndTime(null);
        }
        // 如果新状态为已完成/已关闭，需要计算实际工时
        if (newState.equals(TaskStateEnum.FINISHED.getValue()) || newState.equals(TaskStateEnum.CLOSED.getValue())) {
            newTaskManage.setActualEndTime(now);
            Date actualStartTime = Objects.isNull(oldTaskManage.getActualStartTime()) ? newTaskManage.getActualStartTime() : oldTaskManage.getActualStartTime();
            double actualWorkHour = calculateActualWorkHour(actualStartTime, now, stateLogs, user);
            newTaskManage.setActualWorkHour(actualWorkHour);
        }
        // 如果任务的实际结束时间为空，情况任务的工时
        if (Objects.isNull(newTaskManage.getActualEndTime())) {
            newTaskManage.setActualWorkHour(null);
        }
    }


    /**
     * 计算非工作日天数
     */

    /**
     * 获取任务进度
     *
     * @param state 任务状态
     * @return {@link Integer }
     */
    private Integer getTaskProgress(Integer state) {
        if (TaskStateEnum.FINISHED.getValue().equals(state)) {
            return NumberConstants.ONE_HUNDRED;
        }
        return null;
    }

    /**
     * 检查任务状态
     *
     * @param oldState 原状态
     * @param newState 新状态
     * @return {@link BaseResult }<{@link Object }>
     */
    private BaseResult<Object> checkTaskState(Integer oldState, Integer newState) {
        if (newState.equals(TaskStateEnum.PENDING.getValue()) ||
                (newState.equals(TaskStateEnum.PAUSED.getValue()) && oldState.equals(TaskStateEnum.FINISHED.getValue()))) {
            return BaseResult.ofFail(CoErrorCode.TASK_STATE_NOT_SUPPORT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取所有子任务数量
     *
     * @param taskId 任务id
     * @return {@link BaseResult }<{@link Long }>
     */
    public BaseResult<Long> selectAllSubTaskCount(Long taskId) {
        if (Objects.isNull(taskId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(baseMapper.selectAllSubTaskCount(taskId, user.getOrgId()));
    }

    /**
     * 计算开始时间和结束时间之间的有效工时
     */
    public double calculateWorkHours(Date startTime, Date endTime, CoWorkTime coWorkTime) {
        LocalDateTime startDateTime = startTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        LocalDateTime endDateTime = endTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        LocalDate startDate = startDateTime.toLocalDate();
        LocalDate endDate = endDateTime.toLocalDate();
        DateTime startDay = DateUtil.beginOfDay(startTime);
        DateTime endDay = DateUtil.endOfDay(endTime);
        // 节假日日期
        List<CoHoliday> holidays = coHolidayService.getHolidaysByDate(startDay, endDay, 2, false);
        List<LocalDate> holidayDates = Optional.ofNullable(holidays).orElse(Collections.emptyList())
                .stream().map(holiday -> holiday.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()).toList();
        // 补班日期
        List<CoHoliday> makeupWorks = coHolidayService.getHolidaysByDate(startDay, endDay, 3, true);
        List<LocalDate> makeupWorkDates = Optional.ofNullable(makeupWorks).orElse(Collections.emptyList())
                .stream().map(holiday -> holiday.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()).toList();
        // 如果是同一天
        if (startDate.equals(endDate)) {
            // 检查这一天是否为节假日或周末
            if ((isWeekend(startDate) && !makeupWorkDates.contains(startDate)) || holidayDates.contains(startDate)) {
                return 0.0; // 节假日或周末，直接返回工时为0
            }
            return calculateEffectiveWorkHours(startDateTime, endDateTime, coWorkTime);
        }
        // 计算总天数-周末和节假日天数 + 补班天数
        long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        long nonWorkingDays = countNonWorkingDays(startDate, endDate, holidayDates, makeupWorkDates);
        long workingDays = totalDays - nonWorkingDays;

        // 预计算单日工作秒数
        double dailyWorkHours = calculateDailyWorkHours(coWorkTime);

        // 计算首日的工时
        double startDayHours = calculateEffectiveWorkHours(startDateTime, startDateTime.withHour(23).withMinute(59), coWorkTime);

        // 计算末日的工时
        double endDayHours = calculateEffectiveWorkHours(endDateTime.withHour(0).withMinute(0), endDateTime, coWorkTime);

        // 总工时 = （工作日天数 - 2）* 日工时 + 首日工时 + 末日工时
        return (workingDays - 2) * dailyWorkHours + startDayHours + endDayHours;
    }

    /**
     * 发送新任务消息
     *
     * @param coTaskManages 任务集合
     * @param participants  参与者
     */
    public void sendNewTaskMessage(List<CoTaskManage> coTaskManages, List<CoTaskParticipant> participants) {
        if (CollUtil.isEmpty(coTaskManages) || CollUtil.isEmpty(participants)) {
            return;
        }
        // 按照任务分组
        Map<Long, List<CoTaskParticipant>> participantMap = participants.stream().collect(Collectors.groupingBy(CoTaskParticipant::getTaskId));
        for (CoTaskManage coTaskManage : coTaskManages) {
            if (!participantMap.containsKey(coTaskManage.getTaskId())) {
                continue;
            }
            Set<Long> userIds = participantMap.get(coTaskManage.getTaskId()).stream().map(CoTaskParticipant::getUserId).collect(Collectors.toSet());
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            messageJumpParamVos.add(new MessageJumpParamVo(coTaskManage.getTaskId(), BizSourceBillTypeEnum.TASK.getValue(), coTaskManage.getTaskCode(),
                    coTaskManage.getCreateBy()));
            // 消息体占位符
            Object[] contentParams = {coTaskManage.getTaskCode(), coTaskManage.getTitle()};
            MessagePushParam pushParam = new MessagePushParam(userIds, coTaskManage.getTenantId(), coTaskManage.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.NEW_TASK_MSG, pushParam);
        }
    }

    /**
     * 修改任务逾期提醒
     *
     * @param newCoTaskManage 新任务
     * @param coTaskManageOld 旧任务
     */
    private void updateExpiredRemind(CoTaskManage newCoTaskManage, CoTaskManage coTaskManageOld) {
        Integer newState = newCoTaskManage.getState();
        Date newPlanEndTime = newCoTaskManage.getPlanEndTime();
        Date oldPlanEndTime = coTaskManageOld.getPlanEndTime();
        // 如果任务状态是已完成、暂停、已关闭时，删除任务过期提醒
        if (TaskStateEnum.FINAL_VALUE_LIST.contains(newState)) {
            if (Objects.nonNull(oldPlanEndTime)) {
                xxlJobInfoService.deleteXxlJobAndRelation(Lists.newArrayList(newCoTaskManage.getTaskId()));
            }
        } else {
            if (Objects.isNull(newPlanEndTime) && Objects.nonNull(coTaskManageOld.getPlanEndTime())) {
                // 删除任务过期提醒
                xxlJobInfoService.deleteXxlJobAndRelation(Lists.newArrayList(coTaskManageOld.getTaskId()));
            } else if (Objects.nonNull(newCoTaskManage.getPlanEndTime()) && Objects.isNull(coTaskManageOld.getPlanEndTime())) {
                // 新增任务过期提醒
                saveTaskExpireJob(Lists.newArrayList(newCoTaskManage), newCoTaskManage.getUpdateTime());
            } else if (Objects.nonNull(newCoTaskManage.getPlanEndTime())) {
                if (DateUtil.isSameTime(newCoTaskManage.getPlanEndTime(), coTaskManageOld.getPlanEndTime())) {
                    return;
                }
                // 删除任务过期提醒
                xxlJobInfoService.deleteXxlJobAndRelation(Lists.newArrayList(coTaskManageOld.getTaskId()));
                // 新增任务过期提醒
                saveTaskExpireJob(Lists.newArrayList(newCoTaskManage), newCoTaskManage.getUpdateTime());
            }
        }
    }

    /**
     * 批量保存任务过期提醒任务
     *
     * @param coTaskManages 任务集合
     * @param now           当前时间
     */
    public void saveTaskExpireJob(List<CoTaskManage> coTaskManages, Date now) {
        if (CollUtil.isEmpty(coTaskManages)) {
            return;
        }
        List<XxlJobInsertVo> xxlJobInsertVos = new ArrayList<>();
        for (CoTaskManage coTaskManage : coTaskManages) {
            if (Objects.isNull(coTaskManage.getPlanEndTime())) {
                continue;
            }
            DateTime dateTime = DateUtil.offsetDay(coTaskManage.getPlanEndTime(), -2);
            if (dateTime.isBefore(now)) {
                continue;
            }
            XxlJobInsertVo xxlJobInsertVo = new XxlJobInsertVo(coTaskManage.getTaskId(), ScheduleObjTypeEnum.TASK_EXPIRE_REMIND, dateTime);
            xxlJobInsertVos.add(xxlJobInsertVo);
        }
        if (CollUtil.isEmpty(xxlJobInsertVos)) {
            return;
        }
        xxlJobInfoService.batchInsertXxlJobAndRelation(xxlJobInsertVos);
    }

    /**
     * 发送任务预期消息
     *
     * @param taskId 任务id
     */
    public void sendTaskExpireMessage(Long taskId) {
        CoTaskManage coTaskManage = baseMapper.getTaskById(taskId);
        if (Objects.isNull(coTaskManage)) {
            return;
        }
        List<CoTaskParticipant> participants = taskParticipantService.selectListByTaskIds(Lists.newArrayList(taskId),
                ParticipantTypeEnum.MAIN.getValue(), coTaskManage.getOrgId());
        if (CollUtil.isEmpty(participants)) {
            return;
        }
        // 按照任务分组
        Set<Long> userIds = participants.stream().map(CoTaskParticipant::getUserId).collect(Collectors.toSet());
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(coTaskManage.getTaskId(), BizSourceBillTypeEnum.TASK.getValue(), coTaskManage.getTaskCode(),
                coTaskManage.getCreateBy()));
        // 消息体占位符
        Object[] contentParams = {coTaskManage.getTaskCode(), coTaskManage.getTitle(), DateUtil.format(coTaskManage.getPlanEndTime(), DatePattern.NORM_DATETIME_MINUTE_PATTERN)};
        MessagePushParam pushParam = new MessagePushParam(userIds, coTaskManage.getTenantId(), coTaskManage.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.TASK_EXPIRE_MSG, pushParam);
        // 删除xxlJob
        xxlJobInfoService.deleteXxlJobAndRelation(Lists.newArrayList(taskId));
    }

    /**
     * 指导建议国际化参数调整
     *
     * @param realName 创建人姓名
     * @return I18nParam
     */
    public I18nParam getTaskCommentCreateContent(String realName) {
        return I18nParamBuilder.create()
                .key(TaskConstants.FIRST_TASK_DYNAMIC)
                .addStringField(TaskConstants.TASK_CREATE, realName)
                .build();
    }

    public I18nParam getTaskCommentStatusContent(String realName, Integer beforeStatus, Integer afterStatus) {
        return I18nParamBuilder.create()
                .key(TaskConstants.TASK_STATE_CHANGE)
                .addStringField(TaskConstants.TASK_CREATE, realName)
                .addI18nKeyField(TaskConstants.TASK_BEFORE_STATUS, TaskStateEnum.getI18nKeyByValue(beforeStatus))
                .addI18nKeyField(TaskConstants.TASK_AFTER_STATUS, TaskStateEnum.getI18nKeyByValue(afterStatus))
                .build();
    }

    public double jisuan(Date start, Date end) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoWorkTime coWorkTime = coWorkTimeService.getWorkTimeByOrgId(user.getOrgId());
        if (Objects.isNull(coWorkTime)) {
            throw new ServiceException(CoErrorCode.WORK_TIME_NOT_EXIST);
        }
        return convertToHalfHours(calculateWorkHours(start, end, coWorkTime));
    }
}
