package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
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
import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.entity.CoCollaborativeOffice;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoConferenceRelatedItems;
import com.huake.erp.co.entity.CoConferenceUserDept;
import com.huake.erp.co.entity.CoTaskComment;
import com.huake.erp.co.entity.CoTaskCommentUser;
import com.huake.erp.co.enums.CoConferenceInvitedStatusEnum;
import com.huake.erp.co.enums.CoConferenceRelatedDocTypeEnum;
import com.huake.erp.co.enums.CoConferenceRelatedItemEnum;
import com.huake.erp.co.enums.CoConferenceStatusEnum;
import com.huake.erp.co.enums.CoRelationTypeEnum;
import com.huake.erp.co.vo.common.UserDeptExt;
import com.huake.erp.co.vo.req.CoConferenceAddPlanReqVo;
import com.huake.erp.co.vo.req.CoConferenceAddTaskReqVo;
import com.huake.erp.co.vo.req.CoConferenceBaseInfoVo;
import com.huake.erp.co.vo.req.CoConferenceCancelReqVo;
import com.huake.erp.co.vo.req.CoConferenceRelevanceReqVo;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.co.vo.req.CoConferenceUpsertVo;
import com.huake.erp.co.vo.req.CoPlanTaskReqVo;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManageEditVo;
import com.huake.erp.co.vo.req.task.CoTaskCommentVo;
import com.huake.erp.co.vo.req.task.CoTaskManageEditVo;
import com.huake.erp.co.vo.resp.CoConferenceCountRespVo;
import com.huake.erp.co.vo.resp.CoConferenceDetailRespVo;
import com.huake.erp.co.vo.resp.CoConferenceFunnelRespVo;
import com.huake.erp.co.vo.resp.CoConferenceFunnelSelectVo;
import com.huake.erp.co.vo.resp.CoConferenceLiftNumRespVo;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.co.vo.resp.CoConferenceTypeVo;
import com.huake.erp.co.vo.resp.CoConferenceUserInfoRespVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueOccupationRespVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueVo;
import com.huake.erp.co.vo.resp.CoPlanTaskDataVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.contants.TaskConstants;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.business.SysI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.TaskBaseEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysScheduleExecute;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.service.SysScheduleExecuteService;
import com.huake.erp.system.service.SysScheduleInfoService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.huake.erp.co.enums.CoConferenceNoticeTypeEnum.NOT_NOTIFIED;
import static com.huake.erp.co.enums.CoConferenceStatusEnum.CANCELED;
import static com.huake.erp.co.enums.CoConferenceStatusEnum.CLOSED;
import static com.huake.erp.co.enums.CoConferenceStatusEnum.NOT_STARTED;
import static com.huake.erp.co.enums.CoConferenceStatusEnum.TOWARD;
import static com.huake.erp.co.enums.CoConferenceUserDeptTypeEnum.DEPT;
import static com.huake.erp.co.enums.CoConferenceUserDeptTypeEnum.USER;

/**
 * 会议管理业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.CONFERENCE_FILE, FileObjTypeEnum.CONFERENCE_FILE_CONTENT})
public class CoConferenceMgtService extends ServiceImpl<CoConferenceMgtMapper, CoConferenceBaseInfo> implements IFileObjService {

    private static final List<Integer> NORMAL_STATUS_LIST = Lists.newArrayList(NOT_STARTED.getVal(), TOWARD.getVal(), CLOSED.getVal());
    /**
     * 参会人员或参会部门服务
     */
    @Resource
    private CoConferenceUserDeptService userDeptService;
    @Resource
    private CoConferenceTypeService coConferenceTypeService;
    @Resource
    private CoConferenceVenueService coConferenceVenueService;
    /**
     * 会议/计划/任务 关联关系服务
     */
    @Resource
    private CoCollaborativeOfficeService collaborativeOfficeService;
    /**
     * 纪要/决议/复盘 关联项服务
     */
    @Resource
    private CoConferenceRelatedItemsService relatedItemsService;
    /**
     * 文件上传服务
     */
    @Resource
    private SysFileService sysFileService;
    /**
     * 用户信息
     */
    @Resource
    private SysUserService userService;
    /**
     * 日程服务
     */
    @Resource
    private SysScheduleInfoService scheduleInfoService;
    @Resource
    private SysScheduleExecuteService scheduleExecuteService;
    /**
     * 任务服务
     */
    @Resource
    private CoTaskManageService taskManageService;
    /**
     * 计划服务
     */
    @Resource
    private CoPlanManageService planManageService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private CoTaskCommentService coTaskCommentService;
    @Resource
    private CoTaskCommentUserService coTaskCommentUserService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysParamSettingMapper sysParamSettingMapper;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private I18nConverter i18nConverter;

    private static void jumpMessageTemplate(Set<Long> targetUserIds, SecurityUserInfo user, CoConferenceBaseInfo baseInfo) {
        if (CollUtil.isEmpty(targetUserIds)) {
            return;
        }
        log.info("发送会议邀请消息，会议ID={}, 会议编码={}, 接收人数={}, 接收人IDs={}",
                baseInfo.getId(), baseInfo.getCode(), targetUserIds.size(), targetUserIds);
        MessagePushParam pushParam = new MessagePushParam();
        pushParam.setToIds(targetUserIds);
        pushParam.setTenantId(user.getTenantId());
        pushParam.setOrgId(user.getOrgId());

        // 拼接会议时间格式
        SimpleDateFormat sdf = new SimpleDateFormat("MM/dd EEE HH:mm", Locale.CHINA);
        String formattedStartDate = sdf.format(baseInfo.getAppointmentStartTime());
        SimpleDateFormat timeOnlySdf = new SimpleDateFormat("HH:mm", Locale.CHINA);
        String formattedEndDate = timeOnlySdf.format(baseInfo.getAppointmentEndTime());

        Object[] contentParams = {baseInfo.getModeratorName(),
                baseInfo.getConferenceTheme(),
                formattedStartDate + "-" + formattedEndDate,
                baseInfo.getConferencePlaceName(), baseInfo.getCode()};

        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(baseInfo.getId(), BizSourceBillTypeEnum.CONFERENCE.getValue(), baseInfo.getCode(),
                baseInfo.getCreateBy()));

        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.MEETINGS_SAVED_AND_NOTIFIED, pushParam);
    }

    private static void checkBaseInfoParam(CoConferenceBaseInfoVo baseInfoVo) {
        // 会议主题不能为空
        if (ObjectUtil.isNull(baseInfoVo.getConferenceTheme())) {
            throw new ServiceException(CoErrorCode.MT_THEME_CANNOT_BE_EMPTY);
        }
        // 主持人信息不能为空
        if (ObjectUtil.isNull(baseInfoVo.getModeratorId()) || ObjectUtil.isNull(baseInfoVo.getModeratorName())) {
            throw new ServiceException(CoErrorCode.MT_MODERATOR_INFO_CANNOT_BE_EMPTY);
        }
        // 预约地点不能为空
        if (ObjectUtil.isNull(baseInfoVo.getTemplateId()) && ObjectUtil.isNull(baseInfoVo.getConferencePlace())
                || ObjectUtil.isNull(baseInfoVo.getConferencePlaceName())) {
            throw new ServiceException(CoErrorCode.MT_RESERVATION_LOCATION_CANNOT_EMPTY);
        }
        // 预约时间不能为空
        if (ObjectUtil.isNull(baseInfoVo.getAppointmentStartTime()) || ObjectUtil.isNull(baseInfoVo.getAppointmentEndTime())) {
            throw new ServiceException(CoErrorCode.MT_RESERVATION_TIME_CANNOT_EMPTY);
        }
    }

    private static <T> List<DownListVo> generateDownList(
            List<T> list,
            Function<T, Long> keyExtractor,
            Function<T, String> valueExtractor) {

        // 创建 Map<Long, Set<String>> 来存储键和对应的值集合
        Map<Long, Set<String>> map = list.stream()
                .collect(Collectors.groupingBy(
                        item -> Optional.ofNullable(keyExtractor.apply(item)).orElse(-1L),
                        Collectors.mapping(valueExtractor, Collectors.toSet())
                ));

        // 根据 map 构建 DownListVo 列表
        return map.entrySet().stream()
                .flatMap(entry -> {
                    Long id = entry.getKey();
                    Set<String> values = entry.getValue();
                    if (-1 == id) {
                        values.clear();
                        values.add("空");
                    }
                    if (values.size() == 1) {
                        return Stream.of(new DownListVo(id, values.iterator().next()));
                    } else {
                        return values.stream().map(name -> new DownListVo(id, name));
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * 构建会议基本信息并保存相关联信息
     *
     * @param upsertVo 会议信息
     */
    public CoConferenceBaseInfo buildBaseInfoAndSaveRelatedItems(CoConferenceUpsertVo upsertVo, SecurityUserInfo user) {
        // 生成唯一会议id
        long id = IdWorker.getId();

        // 基础信息构建
        CoConferenceBaseInfoVo baseInfoVo = upsertVo.getConferenceBaseInfoVo();
        CoConferenceBaseInfo baseInfo = new CoConferenceBaseInfo();
        BeanUtils.copyProperties(baseInfoVo, baseInfo);
        baseInfo.setId(id);
        baseInfo.setStatus(NOT_STARTED.getVal());
        // 新获取编码方式
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CONFERENCE_RESERVATION, BizSourceBillTypeEnum.CONFERENCE_RESERVATION,
                id, upsertVo.getConferenceBaseInfoVo().getCode(),
                user.getOrgId(), user.getTenantId());
        baseInfo.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        baseInfo.setOrgId(user.getOrgId());
        baseInfo.setCreateName(user.getRealName());

        // 保存参会人员或参会部门关联关系
        addOrDelUdRelatedInfo(upsertVo, baseInfo);
        return baseInfo;
    }

    /**
     * 新增会议信息
     *
     * @param upsertVo 会议信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public CoConferenceBaseInfo insert(CoConferenceUpsertVo upsertVo) {
        // 校验
        saveAndNotifyCheckParam(upsertVo);

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        upsertVo.setIsNotify(false);
        CoConferenceBaseInfo baseInfo = buildBaseInfoAndSaveRelatedItems(upsertVo, user);
        baseInfo.setNotice(NOT_NOTIFIED.getVal());
        if (ObjectUtil.isNull(baseInfo.getSource())) {
            baseInfo.setSource(NumberConstants.ZERO);
        }
        // 保存会议信息
        save(baseInfo);

        // 初始化"会议纪要 /会议决议（AI 纪要由关联的 AI 云记汇总展示，不存这里）
        List<CoConferenceRelatedItems> initRelatedData = new ArrayList<>();
        CoConferenceRelatedItemEnum[] values = CoConferenceRelatedItemEnum.values();
        for (CoConferenceRelatedItemEnum value : values) {
            CoConferenceRelatedItems relatedItem = new CoConferenceRelatedItems();
            relatedItem.setConferenceId(baseInfo.getId());
            relatedItem.setDocType(value.getVal());
            initRelatedData.add(relatedItem);
        }
        relatedItemsService.saveBatch(initRelatedData);

        //保存任务动态评论信息 （增加xxx创建了任务）
        CoTaskComment createComment = new CoTaskComment();
        createComment.setId(IdWorker.getId());
        createComment.setTaskId(baseInfo.getId());
        createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
        String s = i18nConverter.convertConstant(TaskConstants.FIRST_CONFERENCE_DYNAMIC, UserLocaleContextHolder.getLocale());
        createComment.setContent(StrFormatter.format(s, user.getRealName()));
        createComment.setCreateTime(new Date());
        createComment.setCreateBy(user.getUserId());
        createComment.setTenantId(user.getTenantId());
        createComment.setUserIds(Lists.newArrayList(user.getUserId()));
        this.insertComments(Lists.newArrayList(createComment));

        // 保存文件关联关系
        sysFileService.updateFileRelated(upsertVo.getFileReq(), baseInfo.getId());

        try {
            Long moderatorId = baseInfo.getModeratorId();
            List<CoConferenceUpsertVo.ConfereeInfo> addUsers = upsertVo.getConfereeInfos().getAddUserInfos();
            List<Long> addUserIds = addUsers.stream().map(CoConferenceUpsertVo.ConfereeInfo::getUserId).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(addUserIds)) {
                addUserIds.add(moderatorId);
                Set<Long> targetUserIds = new HashSet<>(addUserIds);
                // 创建日程(仅在会议开始前提醒，包含主持人)
                createSchedule(baseInfo, targetUserIds, user);

                // 发送会议邀请消息时排除当前操作人和主持人
                targetUserIds.remove(user.getUserId());
                targetUserIds.remove(moderatorId);
                log.info("创建会议发送邀请，会议ID={}, 主持人ID={}，已排除主持人", baseInfo.getId(), moderatorId);
                //对接消息推送（保存时提醒
                if (CollUtil.isNotEmpty(targetUserIds)) {
                    jumpMessageTemplate(targetUserIds, user, baseInfo);
                }
            }
        } catch (Exception e) {
            log.error(">>> 创建日程或发送会议邀请失败，相关会议编码：{}，错误信息：{} >>>", baseInfo.getId(), e.toString());
        }
        return baseInfo;
    }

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
     * 创建日程
     *
     * @param baseInfo 会议基本信息
     * @param userSet  参会人员id
     */
    private void createSchedule(CoConferenceBaseInfo baseInfo,
                                Set<Long> userSet,
                                SecurityUserInfo user) {
        SysScheduleInfo scheduleInfo = new SysScheduleInfo();
        scheduleInfo.setScheduleType(NumberConstants.ZERO);
        scheduleInfo.setTargetType(BizSourceBillTypeEnum.CONFERENCE.getValue());
        scheduleInfo.setTargetId(baseInfo.getId());
        scheduleInfo.setTargetCode(baseInfo.getCode());
        scheduleInfo.setTargetShowStr(baseInfo.getConferenceTheme());
        scheduleInfo.setBusinessType(BizSourceBillTypeEnum.CONFERENCE.getValue());
        scheduleInfo.setBusinessId(baseInfo.getId());
        scheduleInfo.setOrgId(baseInfo.getOrgId());
        //组装消息提醒内容
        String stringBuilder = "您的会议" + baseInfo.getCode() +
                baseInfo.getConferenceTheme() + "将在" +
                baseInfo.getEarlyRemindMinute() + "分钟后，在" +
                baseInfo.getConferencePlaceName() + "开始，请及时参会";

        I18nParam scheduleContentI18n = SysI18nParamUtil.getScheduleMeetingInfo(baseInfo.getCode(),
                baseInfo.getConferenceTheme(), baseInfo.getEarlyRemindMinute(), baseInfo.getConferencePlaceName());


        Date date = baseInfo.getAppointmentStartTime();
        scheduleInfo.setCalendarTime(date);
        scheduleInfo.setScheduleContent(stringBuilder);
        scheduleInfo.setScheduleContentI18n(scheduleContentI18n);
        scheduleInfo.setIsRemind(Boolean.TRUE);
        scheduleInfo.setEarlyRemindMinute(baseInfo.getEarlyRemindMinute());
        // 获取参与人对象集合
        Set<UserIdName> userIdNames = userService.listIdNameByUserIds(userSet);
        scheduleInfo.setRemindUsers(userIdNames);
        scheduleInfoService.insert(scheduleInfo, user);
    }

    /**
     * 保存并通知校验参数
     *
     * @param upsertVo 会议信息
     */
    private void saveAndNotifyCheckParam(CoConferenceUpsertVo upsertVo) {
        // 参会人员不能为空
        CoConferenceUpsertVo.Conferee confereeInfos = upsertVo.getConfereeInfos();
        if (CollUtil.isEmpty(confereeInfos.getAddUserInfos())) {
            throw new ServiceException(CoErrorCode.PARTICIPANTS_CANNOT_EMPTY);
        }
        // 参会部门不能为空
        CoConferenceUpsertVo.ParticipatingDept participatingDepts = upsertVo.getParticipatingDepts();
        if (CollUtil.isEmpty(participatingDepts.getAddDeptIds())) {
            throw new ServiceException(CoErrorCode.DEPARTMENT_CANNOT_EMPTY);
        }

        // 校验基本信息参数
        checkBaseInfoParam(upsertVo.getConferenceBaseInfoVo());
    }

//    private static @NotNull CoCollaborativeOffice buildCollaborativeOffice(long correlationId,
//                                                                           long correlationToId,
//                                                                           Integer correlationToType,
//                                                                           SecurityUserInfo user) {
//        CoCollaborativeOffice co = new CoCollaborativeOffice();
//        co.setCorrelationId(correlationId);
//        co.setCorrelationToId(correlationToId);
//        co.setCorrelationToType(correlationToType);
//        co.setCreateTime(new Date());
//        co.setCreateBy(user.getUserId());
//        co.setTenantId(user.getTenantId());
//        return co;
//    }

    /**
     * 保存会议/计划/任务之间的关联关系
     *
     * @param upsertVo 会议信息
     * @param id       会议id
     */
    private void saveRelatedItemInfo(CoConferenceUpsertVo upsertVo, long id, SecurityUserInfo user) {
        // 保存及保存不存在有旧关联数据，所以不用清直接增量
        if (CollUtil.isNotEmpty(upsertVo.getRelatedItems())) {
            List<CoCollaborativeOffice> coList = new LinkedList<>();
            upsertVo.getRelatedItems().forEach(i -> {
                // 双向关联
//                CoCollaborativeOffice co = buildCollaborativeOffice(id, i.getId(), Integer.valueOf(i.getValue()), user);
//                coList.add(co);
//                CoCollaborativeOffice reCo = buildCollaborativeOffice(i.getId(), id, NumberConstants.INTEGER_ONE, user);
//                coList.add(reCo);
            });
            collaborativeOfficeService.saveBatch(coList);
        }
    }

    /**
     * 保存参会人员或参会部门关联关系
     *
     * @param upsertVo 会议信息
     * @param baseInfo 会议基础信息
     */
    private void addOrDelUdRelatedInfo(CoConferenceUpsertVo upsertVo, CoConferenceBaseInfo baseInfo) {
        Long id = baseInfo.getId();
        List<CoConferenceUserDept> addUdList = new LinkedList<>();
        List<Long> delUdList = new LinkedList<>();

        // 删除本次移除的关联数据
        CoConferenceUpsertVo.Conferee confereeInfos = upsertVo.getConfereeInfos();
        CoConferenceUpsertVo.ParticipatingDept participatingDepts = upsertVo.getParticipatingDepts();
        delUdList.addAll(CollectionUtils.isEmpty(confereeInfos.getDelUserIds())
                ? Collections.emptyList() : confereeInfos.getDelUserIds());
        delUdList.addAll(CollectionUtils.isEmpty(participatingDepts.getDelDeptIds())
                ? Collections.emptyList() : participatingDepts.getDelDeptIds());
        if (CollUtil.isNotEmpty(delUdList)) {
            userDeptService.getBaseMapper().delete(new LambdaQueryWrapper<CoConferenceUserDept>()
                    .eq(CoConferenceUserDept::getConferenceId, id)
                    .in(CoConferenceUserDept::getDeptOrUsrId, delUdList));
        }

        // 添加参会人员
        if (CollUtil.isNotEmpty(confereeInfos.getAddUserInfos())) {
            List<CoConferenceUpsertVo.ConfereeInfo> addUserInfos = confereeInfos.getAddUserInfos();
            for (CoConferenceUpsertVo.ConfereeInfo addUserInfo : addUserInfos) {
                CoConferenceUserDept ud = new CoConferenceUserDept();
                ud.setConferenceId(id);
                ud.setDeptOrUsrId(addUserInfo.getUserId());
                ud.setDeptOrUsrType(USER.getVal());
                ud.setDeptOrUsrName(addUserInfo.getRealName());
                if (SecurityUtil.getUser().getUserId().equals(addUserInfo.getUserId())) {
                    ud.setInvitedStatus(CoConferenceInvitedStatusEnum.ACCEPT.getVal());
                }
                addUdList.add(ud);
            }
        }

        // 添加参会部门
        if (CollUtil.isNotEmpty(participatingDepts.getAddDeptIds())) {
            List<Long> addDeptIds = participatingDepts.getAddDeptIds();
            // 根据id获取部门名称
            List<SysDept> sysDepts = deptService.getBaseMapper().selectList(new LambdaQueryWrapper<SysDept>().in(SysDept::getDeptId, addDeptIds));
            if (CollUtil.isNotEmpty(sysDepts)) {
                Map<Long, String> deptNameMap = sysDepts.stream().collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName));
                for (Long addDeptId : addDeptIds) {
                    CoConferenceUserDept ud = new CoConferenceUserDept();
                    ud.setConferenceId(id);
                    ud.setDeptOrUsrId(addDeptId);
                    ud.setDeptOrUsrType(DEPT.getVal());
                    ud.setDeptOrUsrName(deptNameMap.get(addDeptId));
                    addUdList.add(ud);
                }
            }
        }
        // 保存参会人员及部门信息到关联表
        if (CollUtil.isNotEmpty(addUdList)) {
            userDeptService.saveBatch(addUdList);
        }
    }

    /**
     * 删除会议（批量删除）
     *
     * @param ids 会议id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_TO_DELETE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验 只有未开始状态会议可进行删除操作
        // 权限校验，仅主持人和创建人及其上级允许删除
        List<CoConferenceBaseInfo> coConferenceBaseInfos = baseMapper.selectByIds(ids);
        if (coConferenceBaseInfos.size() != ids.size()) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_NOT_EXIST);
        }
        List<Long> userIds = new ArrayList<>();
        List<Long> moderatorIds = coConferenceBaseInfos.stream().map(CoConferenceBaseInfo::getModeratorId).collect(Collectors.toList());
        userIds.addAll(moderatorIds);
        List<Long> createBys = coConferenceBaseInfos.stream().map(CoConferenceBaseInfo::getCreateBy).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(createBys)) {
            userIds.addAll(createBys);
        }

        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(userIds, user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            throw new ServiceException(CoErrorCode.MT_ONLY_MODERATOR_AND_CREATOR_CAN_EDIT);
        }

        // 删除会议
        remove(new LambdaQueryWrapper<CoConferenceBaseInfo>().in(CoConferenceBaseInfo::getId, ids));

        // 删除会议其他信息
        relatedItemsService.remove(new LambdaQueryWrapper<CoConferenceRelatedItems>()
                .in(CoConferenceRelatedItems::getConferenceId, ids));

        // 删除参会人员参会部门关联关系
        userDeptService.remove(new LambdaQueryWrapper<CoConferenceUserDept>()
                .in(CoConferenceUserDept::getConferenceId, ids));

        // 删除 评论等信息
        coTaskCommentService.deleteByTaskIds(ids);

        // 删除会议与任务/计划
        collaborativeOfficeService.deleteBatchByObjectIdAndType(ids, CoRelationTypeEnum.MEETING.getVal());

        //删除会议相关附件
        sysFileService.deleteFileByObjIds(ids);

//        // 对应日程信息设置为无需提醒（临时方案）
//        scheduleInfoService.setScheduleInfoRemindedByTargetIds(ids, BizSourceBillTypeEnum.CONFERENCE.getValue());

        // 删除日程相关信息
        scheduleInfoService.deleteConferenceScheduleInfo(ids);

        // 删除推送消息 及redis中缓存的message提示
        MessagePushUtil.deleteMessageByBillIdsAndBillType(ids, BizSourceBillTypeEnum.CONFERENCE.getValue());

        return BaseResult.ofSuccess();
    }

    /**
     * 修改会议
     *
     * @param id       会议id
     * @param upsertVo 会议信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(Long id, CoConferenceUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoConferenceBaseInfo baseInfo = getById(id);
        if (ObjectUtil.isNull(baseInfo)) {
            throw new ServiceException(CoErrorCode.MT_SELECT_DATA_NOT_EXIST);
        }
        // 权限校验，仅主持人和创建人的数据权限允许
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            throw new ServiceException(CoErrorCode.E71701);
        }

        // 其余信息校验
        checkBaseInfoParam(upsertVo.getConferenceBaseInfoVo());

        // 修改参会人员或参会部门关联关系
        addOrDelUdRelatedInfo(upsertVo, baseInfo);

        // 修改会议纪要 /会议决议
        List<CoConferenceRelatedItems> conferenceRelatedItems = upsertVo.getConferenceRelatedItems();
        relatedItemsService.updateBatchById(conferenceRelatedItems);

        // 修改附件关联
        sysFileService.updateFileRelated(upsertVo.getFileReq(), id);

        //校验是否修改了预约时间开始时间或者会议室地点，需要发送通知或者修改日程内的数据时间
        if (!ObjectUtil.equals(baseInfo.getAppointmentStartTime(), upsertVo.getConferenceBaseInfoVo().getAppointmentStartTime())
                || !ObjectUtil.equals(baseInfo.getConferencePlace(), upsertVo.getConferenceBaseInfoVo().getConferencePlace())
                || !ObjectUtil.equals(baseInfo.getEarlyRemindMinute(), upsertVo.getConferenceBaseInfoVo().getEarlyRemindMinute())) {
            // 清空参会人员的受邀请状态
            userDeptService.update(new LambdaUpdateWrapper<CoConferenceUserDept>().set(CoConferenceUserDept::getInvitedStatus, null).eq(CoConferenceUserDept::getConferenceId, id));

            // 日程处理
            List<SysScheduleInfo> sysScheduleInfos = scheduleInfoService.getBaseMapper().selectList(new LambdaQueryWrapper<SysScheduleInfo>()
                    .eq(SysScheduleInfo::getScheduleType, NumberConstants.ZERO)
                    .eq(SysScheduleInfo::getTargetType, BizSourceBillTypeEnum.CONFERENCE.getValue())
                    .eq(SysScheduleInfo::getTargetId, baseInfo.getId()));
            List<Long> scheduleIds = sysScheduleInfos.stream().map(SysScheduleInfo::getScheduleId).toList();
            if (CollUtil.isNotEmpty(scheduleIds)) {
                // 修改日程内的提示信息
                if (!baseInfo.getAppointmentStartTime().equals(upsertVo.getConferenceBaseInfoVo().getAppointmentStartTime())) {
                    // 提醒内容修改
                    // 修改日程的执行计划
                    Date appointmentStartTime = upsertVo.getConferenceBaseInfoVo().getAppointmentStartTime();
                    Integer earlyRemindMinute = upsertVo.getConferenceBaseInfoVo().getEarlyRemindMinute();


                    // 提醒时间
                    DateTime remindTime = DateUtil.offsetMinute(appointmentStartTime, -earlyRemindMinute);
                    scheduleExecuteService.update(new LambdaUpdateWrapper<SysScheduleExecute>()
                            .set(SysScheduleExecute::getExecuteTime, appointmentStartTime)
                            .set(SysScheduleExecute::getRemindTime, remindTime)
                            .in(SysScheduleExecute::getScheduleId, scheduleIds));
                }

                // 修改日程内 消息提醒内容
                String stringBuilder = "您的会议" + baseInfo.getCode() +
                        upsertVo.getConferenceBaseInfoVo().getConferenceTheme() + "将在" +
                        upsertVo.getConferenceBaseInfoVo().getEarlyRemindMinute() + "分钟后，在" +
                        upsertVo.getConferenceBaseInfoVo().getConferencePlaceName() + "开始，请及时参会";

                I18nParam scheduleContentI18n = SysI18nParamUtil.getScheduleMeetingInfo(baseInfo.getCode(),
                        upsertVo.getConferenceBaseInfoVo().getConferenceTheme(),
                        upsertVo.getConferenceBaseInfoVo().getEarlyRemindMinute(),
                        upsertVo.getConferenceBaseInfoVo().getConferencePlaceName());

                // 创建实体对象设置值
                SysScheduleInfo updateEntity = new SysScheduleInfo();
                updateEntity.setScheduleContent(stringBuilder);
                updateEntity.setScheduleContentI18n(scheduleContentI18n);
                updateEntity.setTargetShowStr(stringBuilder);
                updateEntity.setEarlyRemindMinute(upsertVo.getConferenceBaseInfoVo().getEarlyRemindMinute());

                // 使用 update 方法
                scheduleInfoService.update(updateEntity,
                        new LambdaUpdateWrapper<SysScheduleInfo>()
                                .in(SysScheduleInfo::getScheduleId, scheduleIds));
            }


            //发送消息（修改后给所有参会人员重新发送，排除主持人）
            Long moderatorId = baseInfo.getModeratorId();
            Set<Long> userIds = userDeptService.listUserIdsByConferenceId(id);
            if (CollUtil.isNotEmpty(userIds)) {
                userIds.add(moderatorId);
                Set<Long> targetUserIds = new HashSet<>(userIds);

                BeanUtils.copyProperties(upsertVo.getConferenceBaseInfoVo(), baseInfo);
                // 发送会议邀请消息时排除当前操作人和主持人
                targetUserIds.remove(user.getUserId());
                targetUserIds.remove(moderatorId);
                log.info("修改会议发送邀请，会议ID={}, 主持人ID={}，已排除主持人", baseInfo.getId(), moderatorId);
                if (CollUtil.isNotEmpty(targetUserIds)) {
                    jumpMessageTemplate(targetUserIds, user, baseInfo);
                }
            }
        }

        // 修改会议信息
        CoConferenceBaseInfoVo baseInfoVo = upsertVo.getConferenceBaseInfoVo();
        BeanUtils.copyProperties(baseInfoVo, baseInfo);
        updateById(baseInfo);

        return BaseResult.ofSuccess();
    }

    /**
     * 左侧数量接口
     *
     * @param tab
     */
    public CoConferenceLiftNumRespVo leftNum(Integer tab) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (NumberConstants.INTEGER_ZERO.equals(tab)) {
            // 查询出所有和我相关的会议信息
            return baseMapper.selfLeftNum(user.getOrgId(), user.getUserId());
        } else {
            // 根数数据权限查询所有可见的会议信息
            return baseMapper.permissionLeftNum(new PermissionParamVo(), user.getOrgId());
        }
    }

    /**
     * 会议列表
     *
     * @param reqVo 查询条件
     * @return 分页列表
     */
    public Page<CoConferencePageVo> pageList(CoConferenceReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        setQueryParam(reqVo, orgId);
        Page<CoConferencePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (reqVo.getTab() == 0) {
            return baseMapper.selfPageList(page, reqVo, user.getUserId());
        } else {
            return baseMapper.permissionPageList(page, reqVo);
        }
    }

    public void setQueryParam(CoConferenceReqVo reqVo, Long orgId) {
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CollUtil.isEmpty(reqVo.getConferenceType())) {
            reqVo.setConferenceTypeContainsNegativeOne(false);
        } else {
            reqVo.setConferenceTypeContainsNegativeOne(reqVo.getConferenceType().contains(-1L));
        }
        reqVo.setOrgId(orgId);

        if (CollUtil.isNotEmpty(reqVo.getUserIds()) && reqVo.getUserIds().contains(-1L)) {
            reqVo.setIncludeNullModerator(Boolean.TRUE);
        }
    }

    /**
     * 详情
     *
     * @param id 会议id
     * @return 会议信息
     */
    public BaseResult<CoConferenceDetailRespVo> findById(Long id) {
        CoConferenceBaseInfo baseInfo = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(baseInfo) || !Objects.equals(baseInfo.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.MT_SELECT_DATA_NOT_EXIST);
        }

        // 创建响应对象
        CoConferenceDetailRespVo detailRespVo = new CoConferenceDetailRespVo();
        detailRespVo.setBaseInfo(baseInfo);
        // 查询其余信息
        List<CoConferenceRelatedItems> relatedItems = relatedItemsService.listMeetingRelatedItems(id, null);
        detailRespVo.setRelatedItems(relatedItems);

        // 获取参会人员和参会部门信息
        List<UserDeptExt> userDeptList =
                userDeptService.getBaseMapper().listDeptAndUserByConferenceId(id, Boolean.FALSE);
        List<String> deptList = userDeptList.stream().filter(i -> DEPT.getVal().equals(i.getType())).map(UserDeptExt::getValue).distinct().toList();
        detailRespVo.setDeptIdNames(deptList);
        List<UserDeptExt> userList = userDeptList.stream().filter(i -> USER.getVal().equals(i.getType())).toList();
        detailRespVo.setUserIdNames(userList);

        // 关联项(任务/计划/会议)

        // 附件信息
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(id);
        detailRespVo.setFiles(files);

        // 是否有编辑权限
        // 权限校验，仅主持人和创建人的及其上级可以操作
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && userAndImmediateLeaderIds.contains(user.getUserId())) {
            detailRespVo.setEditPermission(Boolean.TRUE);
        } else {
            detailRespVo.setEditPermission(Boolean.FALSE);
        }

        return BaseResult.ofSuccess(detailRespVo);
    }

    public BaseResult<CoConferenceFunnelRespVo> getFunnelData(CoConferenceReqVo reqVo) {
        CoConferenceFunnelRespVo funnelRespVo = new CoConferenceFunnelRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user.getOrgId());

        List<CoConferenceFunnelSelectVo> coConferenceFunnelSelectVos;
        if (reqVo.getTab() == 0) {
            coConferenceFunnelSelectVos = baseMapper.selfFunnelList(reqVo, user.getUserId());
        } else {
            coConferenceFunnelSelectVos = baseMapper.permissionFunnelList(reqVo);
        }
        if (CollUtil.isNotEmpty(coConferenceFunnelSelectVos)) {
            List<DownListVo> typeList = generateDownList(
                    coConferenceFunnelSelectVos,
                    CoConferenceFunnelSelectVo::getConferenceType,
                    CoConferenceFunnelSelectVo::getConferenceTypeName);
            funnelRespVo.setTypeFunnel(typeList);

            List<DownListVo> moderatorList = generateDownList(
                    coConferenceFunnelSelectVos,
                    CoConferenceFunnelSelectVo::getModeratorId,
                    CoConferenceFunnelSelectVo::getModeratorName);
            funnelRespVo.setModeratorFunnel(moderatorList);

            List<DownListVo> creatorList = generateDownList(
                    coConferenceFunnelSelectVos,
                    CoConferenceFunnelSelectVo::getCreateBy,
                    CoConferenceFunnelSelectVo::getCreateName);
            funnelRespVo.setCreatorFunnel(creatorList);

            List<CoConferenceFunnelSelectVo> userSelectList = coConferenceFunnelSelectVos.stream().filter(item -> USER.getVal().equals(item.getDeptOrUsrType())).toList();
            List<DownListVo> confereeList = generateDownList(
                    userSelectList,
                    CoConferenceFunnelSelectVo::getDeptOrUsrId,
                    CoConferenceFunnelSelectVo::getDeptOrUsrName);
            funnelRespVo.setConfereeFunnel(confereeList);

            List<CoConferenceFunnelSelectVo> deptSelectList = coConferenceFunnelSelectVos.stream().filter(item -> DEPT.getVal().equals(item.getDeptOrUsrType())).toList();
            List<DownListVo> deptList = generateDownList(
                    deptSelectList,
                    CoConferenceFunnelSelectVo::getDeptOrUsrId,
                    CoConferenceFunnelSelectVo::getDeptOrUsrName);
            funnelRespVo.setDeptFunnel(deptList);
        }

        return BaseResult.ofSuccess(funnelRespVo);
    }

    /**
     * 开始会议
     *
     * @param id 会议id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> startConference(Long id) {
        // 开始会议仅主持人或创建人的数据权限 可点击
        CoConferenceBaseInfo baseInfo = getById(id);
        SecurityUserInfo user = SecurityUtil.getUser();

        // 状态校验
        if (!NOT_STARTED.getVal().equals(baseInfo.getStatus())) {
            return BaseResult.ofFail(CoErrorCode.ONLY_MEETINGS_IN_THE_NOT_STARTED_STATUS_CAN_BE_STARTED);
        }

        // 数据权限校验
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            throw new ServiceException(CoErrorCode.MT_ONLY_MODERATOR_CAN_START);
        }

        // 添加进行中动态
        Locale locale = UserLocaleContextHolder.getLocale();
        String s = i18nConverter.convertConstant(TaskConstants.CONFERENCE_STATE_CHANGE, locale);
        String content = StrFormatter.format(s, user.getRealName(),
                CoConferenceStatusEnum.getDescByVal(baseInfo.getStatus(), locale),
                CoConferenceStatusEnum.getDescByVal(CoConferenceStatusEnum.TOWARD.getVal(), locale));
        addComment(id, content, user);

        // 日程相关信息修改（将整个日程变为不提醒）
        scheduleInfoService.updateScheduleNotRemind(id, BizSourceBillTypeEnum.CONFERENCE.getValue());

        // 修改
        update(new LambdaUpdateWrapper<CoConferenceBaseInfo>()
                .set(CoConferenceBaseInfo::getStatus, TOWARD.getVal())
                .set(CoConferenceBaseInfo::getMeetingStartTime, new Date())
                .eq(CoConferenceBaseInfo::getId, id));
        return BaseResult.ofSuccess();
    }

    /**
     * 取消会议
     *
     * @param reqVo 会议修改参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> cancelConference(CoConferenceCancelReqVo reqVo) {
        CoConferenceBaseInfo baseInfo = getById(reqVo.getId());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 会议状态不是未开始 或者执行中的，不能取消
        if (!(NOT_STARTED.getVal().equals(baseInfo.getStatus()) || TOWARD.getVal().equals(baseInfo.getStatus()))) {
            return BaseResult.ofFail(CoErrorCode.MEETING_CANNOT_CANCELLED);
        }
        // 数据权限校验
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            throw new ServiceException(CoErrorCode.E71702);
        }

        Locale locale = UserLocaleContextHolder.getLocale();
        // 添加取消动态
        String s = i18nConverter.convertConstant(TaskConstants.CONFERENCE_STATE_CHANGE, locale);
        String content = StrFormatter.format(s, user.getRealName(),
                CoConferenceStatusEnum.getDescByVal(baseInfo.getStatus(), locale),
                CoConferenceStatusEnum.getDescByVal(CoConferenceStatusEnum.CANCELED.getVal(), locale));
        addComment(reqVo.getId(), content, user);

        // 日程相关信息修改（将整个日程变为不提醒）
        scheduleInfoService.updateScheduleNotRemind(reqVo.getId(), BizSourceBillTypeEnum.CONFERENCE.getValue());

        // 更改状态
        update(new LambdaUpdateWrapper<CoConferenceBaseInfo>()
                .set(CoConferenceBaseInfo::getStatus, CANCELED.getVal())
                .set(CoConferenceBaseInfo::getCancelReason, reqVo.getCancelReason())
                .set(CoConferenceBaseInfo::getCancelBy, user.getUserId())
                .eq(CoConferenceBaseInfo::getId, reqVo.getId()));

        // 取消会议删除日程并推送消息
        try {
            // 删除日程
            scheduleInfoService.remove(new LambdaQueryWrapper<SysScheduleInfo>()
                    .eq(SysScheduleInfo::getBusinessId, reqVo.getId())
                    .eq(SysScheduleInfo::getBusinessType, BizSourceBillTypeEnum.CONFERENCE.getValue()));

            if (Boolean.TRUE.equals(reqVo.getMessage())) {
                pushCancelMessage(reqVo, baseInfo);
            }
        } catch (Exception e) {
            log.error(">>> 取消会议推送告知消息失败 会议id[{}], 错误信息：{} >>>", reqVo.getId(), e.toString());
        }
        return BaseResult.ofSuccess();
    }

    private void pushCancelMessage(CoConferenceCancelReqVo reqVo, CoConferenceBaseInfo baseInfo) {
        // 推送消息(消息模板推送)
        Set<Long> userIds = userDeptService.listUserIdsByConferenceId(reqVo.getId());
        userIds.add(baseInfo.getModeratorId());

        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(userIds);
        messagePushParam.setBodyParam(new MessageBodyParam(new Object[]{baseInfo.getCode(),
                baseInfo.getConferenceTheme()}));

        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(baseInfo.getId(), BizSourceBillTypeEnum.CONFERENCE.getValue(), baseInfo.getCode(),
                baseInfo.getCreateBy()));
        messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.syncPushMessage(MessageKeyEnum.MEETING_CANCELLATION_MESSAGE_ALERT, messagePushParam);
    }

    /**
     * 结束会议
     *
     * @param id 会议id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> endConference(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CoConferenceBaseInfo baseInfo = getById(id);
        // 会议状态不是进行中 当前操作人不是主持人
        if (!TOWARD.getVal().equals(baseInfo.getStatus())) {
            return BaseResult.ofFail(CoErrorCode.MEETING_CANNOT_ENDED);
        }

        // 数据权限校验
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            throw new ServiceException(CoErrorCode.E71703);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        // 添加结束信息
        String s = i18nConverter.convertConstant(TaskConstants.CONFERENCE_STATE_CHANGE, locale);
        String content = StrFormatter.format(s, user.getRealName(),
                CoConferenceStatusEnum.getDescByVal(baseInfo.getStatus(), locale),
                CoConferenceStatusEnum.getDescByVal(CoConferenceStatusEnum.CLOSED.getVal(), locale));
        addComment(id, content, user);

        // 日程相关信息修改（将整个日程变为不提醒）
        scheduleInfoService.updateScheduleNotRemind(id, BizSourceBillTypeEnum.CONFERENCE.getValue());

        update(new LambdaUpdateWrapper<CoConferenceBaseInfo>()
                .set(CoConferenceBaseInfo::getStatus, CLOSED.getVal())
                .set(CoConferenceBaseInfo::getMeetingEndTime, new Date())
                .eq(CoConferenceBaseInfo::getId, id));

        return BaseResult.ofSuccess();
    }


    /**
     * 关联会议列表
     *
     * @param reqVo 查询参数
     * @return 列表信息
     */
    public BaseResult<Page<CoConferencePageVo>> relatedMeeting(CoConferenceReqVo reqVo) {
        Page<CoConferencePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CoConferencePageVo> iPage = baseMapper.listRelationMeeting(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据关联id查询会议信息（提供给计划，任务）
     *
     * @param reqVo 请求参数
     * @return 会议列表
     */
    public BaseResult<List<CoConferenceBaseInfo>> findListByCorrelationId(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        if (CollUtil.isEmpty(relationIds)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        CoConferenceReqVo pageReqVo = new CoConferenceReqVo();
        pageReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        pageReqVo.setConferenceIds(Lists.newArrayList(relationIds));
        if (CollUtil.isNotEmpty(reqVo.getStates())) {
            pageReqVo.setStatuses(reqVo.getStates());
        }
        if (CollUtil.isEmpty(reqVo.getConferenceType())) {
            pageReqVo.setConferenceTypeContainsNegativeOne(false);
        } else {
            pageReqVo.setConferenceType(reqVo.getConferenceType());
            pageReqVo.setConferenceTypeContainsNegativeOne(reqVo.getConferenceType().contains(-1L));
        }
        List<CoConferenceBaseInfo> conferenceBaseInfos = baseMapper.relatedList(pageReqVo);
        return BaseResult.ofSuccess(conferenceBaseInfos);
    }

    public BaseResult<List<DownListVo>> relatedCorrelationTypeFunnel(CoRelationReqVo reqVo) {
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(reqVo);
        if (CollUtil.isEmpty(relationIds)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        CoConferenceReqVo pageReqVo = new CoConferenceReqVo();
        pageReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        pageReqVo.setConferenceIds(Lists.newArrayList(relationIds));
        List<DownListVo> conferenceBaseInfos = baseMapper.relatedCorrelationTypeFunnel(pageReqVo);
        return BaseResult.ofSuccess(conferenceBaseInfos);
    }

    public BaseResult<CoConferenceCountRespVo> relatedCount(Long id) {
        CoConferenceCountRespVo conferenceCountRespVo = new CoConferenceCountRespVo();
        // 动态评论数量
        conferenceCountRespVo.setCommentNum(coTaskCommentService.selectCommentCountByTaskId(id));
        // 任务数量
        CoRelationReqVo reqVo = new CoRelationReqVo();
        reqVo.setObjectId(id);
        reqVo.setObjectType(CoRelationTypeEnum.MEETING.getVal());
        reqVo.setRelationType(CoRelationTypeEnum.TASK.getVal());
        conferenceCountRespVo.setTaskNum(collaborativeOfficeService.getCountByRelationReqVo(reqVo));
        // 会议数量
        reqVo.setRelationType(CoRelationTypeEnum.MEETING.getVal());
        conferenceCountRespVo.setConferenceNum(collaborativeOfficeService.getCountByRelationReqVo(reqVo));
        // 计划数量
        CoRelationReqVo planReqVo = new CoRelationReqVo();
        planReqVo.setObjectId(id);
        planReqVo.setObjectType(CoRelationTypeEnum.MEETING.getVal());
        planReqVo.setRelationType(CoRelationTypeEnum.PLAN.getVal());
        conferenceCountRespVo.setPlanNum(collaborativeOfficeService.getCountByRelationReqVo(planReqVo));
        // 附件数量
        conferenceCountRespVo.setFileNum(fileRelatedSearchService.getFileCountByObjectId(id, FileObjTypeEnum.CONFERENCE_FILE.getObjType()));
        return BaseResult.ofSuccess(conferenceCountRespVo);
    }

    /**
     * 查看参会人员
     *
     * @param id 会议id
     * @return 人员列表
     */
    public BaseResult<Page<CoConferenceUserInfoRespVo>> viewParticipants(Long id, PageVO pageVO) {
        Page<CoConferenceUserInfoRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        List<CoConferenceUserDept> list = userDeptService.list(new LambdaQueryWrapper<CoConferenceUserDept>()
                .eq(CoConferenceUserDept::getConferenceId, id)
                .eq(CoConferenceUserDept::getDeptOrUsrType, USER.getVal()));
        List<Long> userIds = list.stream().map(CoConferenceUserDept::getDeptOrUsrId).toList();
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofSuccess(page);
        }
        Page<CoConferenceUserInfoRespVo> iPage = userService.listByParticipantsMeetingUserIds(page, userIds);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询没有关联计划或任务的会议信息（提供给计划，任务）
     *
     * @param relationReqVo 计划或任务类型
     * @return 会议列表
     */
    public BaseResult<Page<CoConferencePageVo>> findListByUnCorrelationId(CoRelationReqVo relationReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        relationReqVo.setOrgId(user.getOrgId());
        Set<Long> relationIds = collaborativeOfficeService.getRelationIdsByReqVo(relationReqVo);
        Page<CoConferencePageVo> page = new Page<>(relationReqVo.getPageNum(), relationReqVo.getPageSize());
        CoConferenceReqVo reqVo = new CoConferenceReqVo();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setCategory(0);
        reqVo.setStatuses(NORMAL_STATUS_LIST);
        if (CollUtil.isNotEmpty(relationIds)) {
            reqVo.setExcludeConferenceIds(Lists.newArrayList(relationIds));
        }
        if (StrUtil.isNotEmpty(relationReqVo.getKeyword())) {
            reqVo.setRelationKeyWord(relationReqVo.getKeyword());
        }
        // 根据会议id查询会议列表信息
        return BaseResult.ofSuccess(baseMapper.permissionPageList(page, reqVo));
    }

    /**
     * 会议查询计划，任务信息
     *
     * @param req d
     * @return s
     */
    public BaseResult<Page<CoPlanTaskDataVo>> planTaskData(CoPlanTaskReqVo req) {
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<CoPlanTaskReqVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        return BaseResult.ofSuccess(baseMapper.planTaskData(page, req));
    }


    /**
     * 会议详情-新增任务
     *
     * @param reqVo 任务新增VO
     * @return 是否有错
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> detailsInsertTask(CoConferenceAddTaskReqVo reqVo) {
        BaseResult<CoTaskManageEditVo> insert = taskManageService.insert(reqVo);
        if (insert.isSuccess()) {
            CoTaskManageEditVo data = insert.getData();
            // 创建关联关系
            CoConferenceRelevanceReqVo relevanceReqVo = new CoConferenceRelevanceReqVo();
            relevanceReqVo.setId(reqVo.getId());
            relevanceReqVo.setIdType(reqVo.getIdType());
            relevanceReqVo.setRelevanceId(data.getTaskId());
            relevanceReqVo.setType(CoConferenceRelatedDocTypeEnum.TASK.getVal());
//            relatedItemsService.relevance(relevanceReqVo);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 会议详情-新增计划
     *
     * @param reqVo 任务新增VO
     * @return 是否有错
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> detailsInsertPlan(CoConferenceAddPlanReqVo reqVo) {
        BaseResult<CoPlanManageEditVo> insert = planManageService.insert(reqVo);
        if (insert.isSuccess()) {
            CoPlanManageEditVo data = insert.getData();
            // 创建关联关系
            CoConferenceRelevanceReqVo relevanceReqVo = new CoConferenceRelevanceReqVo();
            relevanceReqVo.setId(reqVo.getId());
            relevanceReqVo.setIdType(reqVo.getIdType());
            relevanceReqVo.setRelevanceId(data.getPlanId());
            relevanceReqVo.setType(CoConferenceRelatedDocTypeEnum.PLAN.getVal());
//            relatedItemsService.relevance(relevanceReqVo);
        }
        return BaseResult.ofSuccess();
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
        List<CoConferenceBaseInfo> manages = this.list(new LambdaQueryWrapper<CoConferenceBaseInfo>()
                .in(CoConferenceBaseInfo::getId, ids));
        for (CoConferenceBaseInfo info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }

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

    public List<CoTaskComment> getAllChildren(Long parentId) {
        List<CoTaskComment> children = coTaskCommentService.list(new LambdaQueryWrapper<CoTaskComment>().eq(CoTaskComment::getParentId, parentId));
        List<CoTaskComment> allChildren = new ArrayList<>();
        for (CoTaskComment child : children) {
            allChildren.add(child);
            allChildren.addAll(getAllChildren(child.getId()));
        }
        return allChildren;
    }

    public BaseResult<List<CoTaskComment>> getCommentByTaskId(Long conferenceId) {
        List<CoTaskComment> result = coTaskCommentService.list(new LambdaQueryWrapper<CoTaskComment>()
                .eq(CoTaskComment::getTaskId, conferenceId)
                .orderByDesc(CoTaskComment::getCreateTime));
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<CoConferenceTypeVo>> getTypeList() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(coConferenceTypeService.selectAvailableTypeByOrgId(user.getOrgId()));

    }

    public BaseResult<List<CoConferenceVenueVo>> getVenueList() {
        return BaseResult.ofSuccess(coConferenceVenueService.selectAvailableVenueByOrgId(SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 查询当前组织会议室的会议及面谈占用，仅返回时间段，不暴露任务内容。
     *
     * @param id 会议室ID
     * @param conferenceId 排除的会议ID，可为空
     * @param talkId 排除的面谈ID，可为空
     * @param selectDate 查询日期
     * @return 会议室占用时段
     */
    public BaseResult<List<CoConferenceVenueOccupationRespVo>> getVenueOccupationTime(
            Long id, Long conferenceId, Long talkId, Date selectDate) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        DateTime startTime = DateUtil.beginOfDay(selectDate);
        DateTime endTime = DateUtil.endOfDay(selectDate);
        // 会议、面谈分别排除自身，资源占用不按任务查看权限过滤。
        return BaseResult.ofSuccess(baseMapper.getVenueOccupationTime(
                id, startTime, endTime, simpleUser.getOrgId(), conferenceId, talkId));
    }

    public BaseResult<Integer> changeStatus(CoConferenceCancelReqVo reqVo) {
        Long id = reqVo.getId();
        CoConferenceBaseInfo baseInfo = getById(id);
        if (ObjectUtil.isNull(baseInfo)) {
            return BaseResult.ofFail(CoErrorCode.CO_CONFERENCE_IS_CLOSE);
        }
        if (CLOSED.getVal().equals(baseInfo.getStatus()) || CANCELED.getVal().equals(baseInfo.getStatus())) {
            return BaseResult.ofFail(CoErrorCode.TASK_STATE_NOT_SUPPORT);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            throw new ServiceException(CoErrorCode.E71705);
        }
        Locale locale = UserLocaleContextHolder.getLocale();

        // 添加动态
        String s = i18nConverter.convertConstant(TaskConstants.CONFERENCE_STATE_CHANGE, locale);
        String content = StrFormatter.format(s, user.getRealName(),
                CoConferenceStatusEnum.getDescByVal(baseInfo.getStatus(), locale),
                CoConferenceStatusEnum.getDescByVal(reqVo.getTargetStatus(), locale));
        addComment(id, content, user);
        if (NOT_STARTED.getVal().equals(baseInfo.getStatus())) {
            if (CLOSED.getVal().equals(reqVo.getTargetStatus())) {
                return BaseResult.ofFail(CoErrorCode.TASK_STATE_NOT_SUPPORT);
            }
            if (TOWARD.getVal().equals(reqVo.getTargetStatus())) {
                // 修改实际开始时间
                baseInfo.setStatus(reqVo.getTargetStatus());
                baseInfo.setMeetingStartTime(new Date());
                updateById(baseInfo);
            }
            if (CANCELED.getVal().equals(reqVo.getTargetStatus())) {
                // 保存信息及发送消息
                baseInfo.setStatus(reqVo.getTargetStatus());
                baseInfo.setCancelReason(reqVo.getCancelReason());
                if (Boolean.TRUE.equals(reqVo.getMessage())) {
                    pushCancelMessage(reqVo, baseInfo);
                }
                updateById(baseInfo);
            }
            // 日程相关信息修改（将整个日程变为不提醒）
            scheduleInfoService.updateScheduleNotRemind(id, BizSourceBillTypeEnum.CONFERENCE.getValue());
        }

        if (TOWARD.getVal().equals(baseInfo.getStatus())) {
            if (NOT_STARTED.getVal().equals(reqVo.getTargetStatus())) {
                // 清空实际开始时间
                baseInfo.setStatus(reqVo.getTargetStatus());
                baseInfo.setMeetingStartTime(null);
                updateById(baseInfo);
                // 日程相关信息修改（将整个日程变为提醒）
                scheduleInfoService.updateScheduleBeRemind(id, BizSourceBillTypeEnum.CONFERENCE.getValue());
            }
            if (CLOSED.getVal().equals(reqVo.getTargetStatus())) {
                // 修改实际结束时间
                baseInfo.setStatus(reqVo.getTargetStatus());
                baseInfo.setMeetingEndTime(new Date());
                updateById(baseInfo);
                // 日程相关信息修改（将整个日程变为不提醒）
                scheduleInfoService.updateScheduleNotRemind(id, BizSourceBillTypeEnum.CONFERENCE.getValue());
            }
            if (CANCELED.getVal().equals(reqVo.getTargetStatus())) {
                baseInfo.setStatus(reqVo.getTargetStatus());
                baseInfo.setCancelReason(reqVo.getCancelReason());
                updateById(baseInfo);
                // 日程相关信息修改（将整个日程变为不提醒）
                scheduleInfoService.updateScheduleNotRemind(id, BizSourceBillTypeEnum.CONFERENCE.getValue());
            }
        }

        return BaseResult.ofSuccess();
    }

    private void addComment(Long taskId, String content, SecurityUserInfo user) {
        CoTaskComment createComment = new CoTaskComment();
        createComment.setId(IdWorker.getId());
        createComment.setTaskId(taskId);
        createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
        createComment.setContent(content);
        createComment.setUserIds(Lists.newArrayList(user.getUserId()));
        createComment.setCreateTime(new Date());
        createComment.setCreateBy(user.getUserId());
        createComment.setTenantId(user.getTenantId());
        insertComments(Lists.newArrayList(createComment));
    }

    public BaseResult<Integer> changeInvitedStatus(Long id, Integer status) {
        CoConferenceBaseInfo baseInfo = getById(id);
        if (ObjectUtil.isNull(baseInfo)) {
            return BaseResult.ofFail(CoErrorCode.CO_CONFERENCE_IS_CLOSE);
        }
        userDeptService.update(new LambdaUpdateWrapper<CoConferenceUserDept>()
                .set(CoConferenceUserDept::getInvitedStatus, status)
                .eq(CoConferenceUserDept::getConferenceId, id)
                .eq(CoConferenceUserDept::getDeptOrUsrType, USER.getVal())
                .eq(CoConferenceUserDept::getDeptOrUsrId, SecurityUtil.getUser().getUserId()));
        if (status.equals(NumberConstants.THREE)) {
            // 设置本人的日程提醒为已完成
            scheduleInfoService.updateUserSelfScheduleStatus(id, BizSourceBillTypeEnum.CONFERENCE.getValue(),
                    SecurityUtil.getUser().getUserId(), Boolean.FALSE);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 定时任务修改
     *
     * @return
     */
    public String autoStartOrEndHandler() {
        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        //记录成功任务个数
        AtomicReference<Integer> totalTasks = new AtomicReference<>(0);
        AtomicReference<Integer> successTasks = new AtomicReference<>(0);

        // 查询预计开始时间及预计结束时间在当前60秒前后的会议
        List<CoConferenceBaseInfo> needRemindAutoDispose = baseMapper.getNeedRemindAutoDispose();
        totalTasks.set(needRemindAutoDispose.size());
        if (CollUtil.isNotEmpty(needRemindAutoDispose)) {
            // 根据开始时间和结束时间分类
            Map<Integer, List<CoConferenceBaseInfo>> map = needRemindAutoDispose.stream().collect(Collectors.groupingBy(CoConferenceBaseInfo::getAutoType));
            if (map.containsKey(0)) {
                // 开始时间在本次自动设置范围内
                List<CoConferenceBaseInfo> coConferenceBaseInfos = map.get(0);
                Map<Long, List<CoConferenceBaseInfo>> orgConferenceMap = coConferenceBaseInfos.stream().collect(Collectors.groupingBy(CoConferenceBaseInfo::getOrgId));
                for (Map.Entry<Long, List<CoConferenceBaseInfo>> orgConferenceEntry : orgConferenceMap.entrySet()) {
                    // 查询系统参数中是否开启
                    SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                            SysParamKeyEnum.AUTO_START_MEETING_AT_SCHEDULED.getParamKey(), orgConferenceEntry.getKey());
                    if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                        //修改实际开始时间
                        List<Long> conferenceIds = orgConferenceEntry.getValue().stream().map(CoConferenceBaseInfo::getId).toList();
                        autoStartConference(conferenceIds, new Date(), TOWARD.getVal());

                        // 记录 自动修改的动态
                        String content = StrFormatter.format("根据会议预约开始时间，系统自动开始当前会议。");
                        autoTaskComment(orgConferenceEntry, content);
                    }
                }
            }

            if (map.containsKey(1)) {
                // 结束时间在自动设置范围内
                List<CoConferenceBaseInfo> coConferenceBaseInfos = map.get(1);
                Map<Long, List<CoConferenceBaseInfo>> orgConferenceMap = coConferenceBaseInfos.stream().collect(Collectors.groupingBy(CoConferenceBaseInfo::getOrgId));
                for (Map.Entry<Long, List<CoConferenceBaseInfo>> orgConferenceEntry : orgConferenceMap.entrySet()) {
                    // 查询系统参数中是否开启
                    SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                            SysParamKeyEnum.AUTO_END_MEETING_AT_SCHEDULED.getParamKey(), orgConferenceEntry.getKey());
                    if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                        //修改实际开始时间
                        List<Long> conferenceIds = orgConferenceEntry.getValue().stream().map(CoConferenceBaseInfo::getId).toList();
                        autoEndConference(conferenceIds, new Date(), CLOSED.getVal());

                        // 记录 自动修改的动态
                        String content = StrFormatter.format("根据会议预约结束时间，系统自动结束当前会议。");
                        autoTaskComment(orgConferenceEntry, content);
                    }
                }
            }
        }
        //返回XXL-JOB执行备注
        return StrUtil.format(xxlSuccessResponse, totalTasks, successTasks);
    }

    private void autoStartConference(List<Long> conferenceIds, Date date, Integer val) {
        baseMapper.autoStartConference(conferenceIds, date, val);
    }

    private void autoEndConference(List<Long> conferenceIds, Date date, Integer val) {
        baseMapper.autoEndConference(conferenceIds, date, val);
    }

    private void autoTaskComment(Map.Entry<Long, List<CoConferenceBaseInfo>> orgConferenceEntry, String content) {
        List<CoTaskComment> list = new ArrayList<>();
        for (CoConferenceBaseInfo coConferenceBaseInfo : orgConferenceEntry.getValue()) {
            CoTaskComment createComment = new CoTaskComment();
            createComment.setId(IdWorker.getId());
            createComment.setTaskId(coConferenceBaseInfo.getId());
            createComment.setCommentType(TaskBaseEnum.DYNAMIC.getValue());
            createComment.setContent(content);
            createComment.setCreateTime(new Date());
            createComment.setCreateBy(CommonConstants.SYSTEM_BY);
            createComment.setTenantId(coConferenceBaseInfo.getTenantId());
            createComment.setUserIds(Lists.newArrayList(coConferenceBaseInfo.getModeratorId()));
            list.add(createComment);
        }
        insertComments(list);
    }

    public BaseResult<Integer> changeVaild(CoConferenceCancelReqVo reqVo) {
        Long id = reqVo.getId();
        CoConferenceBaseInfo baseInfo = getById(id);
        if (ObjectUtil.isNull(baseInfo)) {
            return BaseResult.ofFail(CoErrorCode.CO_CONFERENCE_IS_CLOSE);
        }
        if (CLOSED.getVal().equals(baseInfo.getStatus()) || CANCELED.getVal().equals(baseInfo.getStatus())) {
            return BaseResult.ofFail(CoErrorCode.TASK_STATE_NOT_SUPPORT);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> userAndImmediateLeaderIds = userQueryService.selectUsersImmediateLeadersManager(CollUtil.newArrayList(baseInfo.getModeratorId(), baseInfo.getCreateBy()), user.getOrgId());
        if (CollUtil.isNotEmpty(userAndImmediateLeaderIds) && !userAndImmediateLeaderIds.contains(user.getUserId())) {
            return BaseResult.ofFail(CoErrorCode.E71705);
        }
        return BaseResult.ofSuccess();
    }
}
