package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.business.SysI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.ScheduleSourceEnum;
import com.huake.erp.model.base.enums.SortTypeEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysScheduleExecute;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.model.system.entity.SysScheduleUser;
import com.huake.erp.model.system.enums.ScheduleRemindTimeEnum;
import com.huake.erp.model.system.vo.req.CustomerSysScheduleReqVo;
import com.huake.erp.model.system.vo.req.SysScheduleCrmInfoMsgVo;
import com.huake.erp.model.system.vo.req.SysScheduleMoveVo;
import com.huake.erp.model.system.vo.resp.CustomerSysScheduleVo;
import com.huake.erp.model.system.vo.resp.ScheduleDateVo;
import com.huake.erp.model.system.vo.resp.SysCalendarHolidayVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.api.constants.SystemConstants;
import com.huake.erp.system.dao.SysScheduleInfoMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 日程信息信息表(SysScheduleInfo)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-17
 */
@Slf4j
@Service
public class SysScheduleInfoService extends ServiceImpl<SysScheduleInfoMapper, SysScheduleInfo> {

    @Resource
    private CrmFollowupSourceAccessService sourceAccessService;

    @Resource
    private SysScheduleUserService scheduleUserService;
    @Resource
    private SysScheduleExecuteService scheduleExecuteService;
    @Resource
    private SysScheduleInfoMapper scheduleInfoMapper;
    @Resource
    private SysUserService userService;
    @Resource
    private SysDelayMessageService sysDelayMessageService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private SysCalendarHolidayService calendarHolidayService;

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 通过ID查询单条数据
     *
     * @param scheduleId 主键
     * @return 实例对象
     */
    public BaseResult<SysScheduleInfo> queryById(Long scheduleId) {
        return queryById(scheduleId, null);
    }

    /**
     * 查询日程详情；执行实例 ID 仅用于定位其时间，完成状态仍按日程和人员维护。
     *
     * @param scheduleId 日程 ID
     * @param executeId 可选执行实例 ID
     * @return 日程详情
     */
    public BaseResult<SysScheduleInfo> queryById(Long scheduleId, Long executeId) {
        SysScheduleInfo data = this.scheduleInfoMapper.queryById(scheduleId);
        // 不存在、已删除或属于其他组织的日程按无数据处理。
        if (ObjectUtil.isNull(data) || !Objects.equals(data.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        sourceAccessService.requireReadable(scheduleId, 4);
        if (executeId != null) {
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            Date executeTime = scheduleInfoMapper.selectExecuteTime(scheduleId, executeId,
                    simpleUser.getOrgId(), simpleUser.getTenantId());
            if (executeTime == null) {
                return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            data.setCalendarTime(executeTime);
        }
        if (ObjectUtil.isNotNull(data)) {
            SysScheduleUser sysScheduleUser = scheduleUserService.getBaseMapper()
                    .selectOne(new LambdaQueryWrapper<SysScheduleUser>()
                            .eq(SysScheduleUser::getScheduleId, scheduleId)
                            .eq(SysScheduleUser::getUserId, SecurityUtil.getUser().getUserId()));
            if (ObjectUtil.isNotNull(sysScheduleUser)) {
                data.setUserScheduleStatus(sysScheduleUser.getUserScheduleStatus());
            }
            i18nConverter.convertData(Collections.singletonList(data), SysScheduleInfo::getScheduleContentI18n,
                    SysScheduleInfo::setScheduleContent, UserLocaleContextHolder.getLocale().getLanguage());
        }
        SysUser user = userService.getUserInfoByUserId(data.getCreateBy());
        if (user != null) {
            data.setCreateName(user.getRealName());
        }
        return BaseResult.ofSuccess(data);
    }


    /**
     * 新增数据
     *
     * @param scheduleInfo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysScheduleInfo> insert(SysScheduleInfo scheduleInfo, SecurityUserInfo userInfo) {
        scheduleInfo.setOrgId(userInfo.getOrgId());
        if (CharSequenceUtil.isBlank(scheduleInfo.getThemeColour())) {
            scheduleInfo.setThemeColour("#3077FF");
        }
        scheduleInfo.setUpdateTime(DateUtils.truncate(new Date(), Calendar.SECOND));
        this.scheduleInfoMapper.insert(scheduleInfo);
        // 保存日程和联系人关联关系
        scheduleUserService.saveScheduleUserRel(scheduleInfo.getScheduleId(), scheduleInfo.getRemindUsers(), userInfo);
        // 生成日程执行计划
        scheduleExecuteService.generateExecutePlan(scheduleInfo);
        if (Objects.equals(scheduleInfo.getTargetType(), BizSourceBillTypeEnum.CUSTOMER.getValue())) {
            crmFollowedUpCommonService.refreshScheduleFollowupItems(userInfo.getOrgId(), userInfo.getTenantId(),
                    Collections.singletonList(scheduleInfo.getScheduleId()));
        }
        // 发布
        publishSchedule(scheduleInfo);
        // 新建客户日程刷新客户ES（私海高级搜索按日程创建时间筛选）
        handlerCustomerEsRefresh(Collections.singletonList(scheduleInfo));
        return BaseResult.ofSuccess(scheduleInfo);
    }


    /**
     * 修改数据
     *
     * @param scheduleRemind 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysScheduleInfo> update(SysScheduleInfo scheduleRemind) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 确认日程有效后再更新参与人和执行计划。
        SysScheduleInfo oldData = baseMapper.queryById(scheduleRemind.getScheduleId());
        if (oldData == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        Map<Long, Integer> existingStatuses = scheduleUserService.list(
                        new LambdaQueryWrapper<SysScheduleUser>()
                                .eq(SysScheduleUser::getScheduleId, scheduleRemind.getScheduleId()))
                .stream().collect(Collectors.toMap(SysScheduleUser::getUserId,
                        scheduleUser -> Objects.requireNonNullElse(scheduleUser.getUserScheduleStatus(), 0),
                        (first, second) -> first));
        // 保存日程和联系人关联关系
        scheduleUserService.deleteScheduleUserRel(Lists.newArrayList(scheduleRemind.getScheduleId()));
        scheduleUserService.saveScheduleUserRel(scheduleRemind.getScheduleId(), scheduleRemind.getRemindUsers(),
                user, existingStatuses);
        // 生成日程执行计划
        scheduleExecuteService.reGenerateExecutePlan(scheduleRemind);
        // 更新日程信息
        scheduleRemind.setUpdateBy(user.getUserId());
        scheduleRemind.setUpdateTime(DateUtils.truncate(new Date(), Calendar.SECOND));
        this.scheduleInfoMapper.updateById(scheduleRemind);
        List<Long> affectedCustomers = customerIds(Lists.newArrayList(oldData, scheduleRemind));
        if (!affectedCustomers.isEmpty()) {
            crmFollowedUpCommonService.refreshScheduleFollowupItems(user.getOrgId(), user.getTenantId(),
                    List.of(scheduleRemind.getScheduleId()), affectedCustomers);
        }
        publishSchedule(scheduleRemind);
        // 修改客户日程刷新新旧客户ES（目标客户可能变更，两侧都要保证日程筛选数据同步）
        handlerCustomerEsRefresh(Lists.newArrayList(oldData, scheduleRemind));
        return BaseResult.ofSuccess(scheduleRemind);
    }


    /**
     * 从日历移动有效日程的执行时间。
     *
     * @param moveVo 日程 ID 和目标时间
     * @return 日程更新结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysScheduleInfo> moveEdit(SysScheduleMoveVo moveVo) {
        SysScheduleInfo data = this.scheduleInfoMapper.queryById(moveVo.getScheduleId());
        if (data == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        data.setCalendarTime(moveVo.getCalendarTime());
        return update(data);
    }

    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchDeleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 查询数据后面删除数据做准备
        List<SysScheduleInfo> sysScheduleInfoList = baseMapper.queryByIdList(ids);
        // 删除日程以及参与人员关联数据
        scheduleUserService.deleteScheduleUserRel(ids);
        // 删除日程执行计划
        scheduleExecuteService.deleteExecutePlanByScheduleId(ids);
        List<Long> customerScheduleIds = sysScheduleInfoList.stream()
                .filter(schedule -> Objects.equals(
                        schedule.getTargetType(), BizSourceBillTypeEnum.CUSTOMER.getValue()))
                .map(SysScheduleInfo::getScheduleId)
                .toList();

        int deletedCount = baseMapper.deleteBatchIds(ids);

        if (CollUtil.isNotEmpty(customerScheduleIds)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            crmFollowedUpCommonService.refreshScheduleFollowupItems(
                    user.getOrgId(), user.getTenantId(), customerScheduleIds, customerIds(sysScheduleInfoList));
        }

        // 删除客户日程后刷新客户ES
        handlerCustomerEsRefresh(sysScheduleInfoList);

        return BaseResult.ofSuccess(deletedCount);
    }

    /**
     * 日程增删改后刷新涉及客户的ES文档（私海高级搜索按日程创建时间筛选，需与数据库保持一致），
     * 仅客户日程（target_type=58）触发，非客户数据会被过滤
     *
     * @param scheduleInfoList 涉及的日程数据集合
     */
    private void handlerCustomerEsRefresh(List<SysScheduleInfo> scheduleInfoList) {
        if (CollUtil.isEmpty(scheduleInfoList)) {
            return;
        }
        List<Long> customerIdList = scheduleInfoList.stream()
                .filter(schedule -> Objects.equals(schedule.getTargetType(), BizSourceBillTypeEnum.CUSTOMER.getValue()))
                .map(SysScheduleInfo::getTargetId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        crmFollowedUpCommonService.refreshCustomerEsByCustomerIds(customerIdList);
    }

    /**
     * 我的日程视图 按周展示或按月展示
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return #{@link SysScheduleInfo}
     */
    public BaseResult<List<ScheduleDateVo>> getMySchedule(Date startDate, Date endDate) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        startDate = DateUtil.beginOfDay(startDate);
        endDate = DateUtil.endOfDay(endDate);
        // 查询我的所有日程
        List<SysScheduleInfo> scheduleInfos = this.scheduleInfoMapper.getList(
                user.getUserId(), user.getOrgId(), startDate, endDate);
        List<SysCalendarHolidayVo> holidayVos = calendarHolidayService.queryCalendarHolidayVos(startDate, endDate);
        Map<String, List<SysCalendarHolidayVo>> holidayMap = holidayVos.stream()
                .collect(Collectors.groupingBy(SysCalendarHolidayVo::getHolidayDate));

        // 计算日历展示周期 yyyy-mm-dd ~ yyyy-mm-dd，节日和日程并行返回。
        List<DateTime> dateTimes = DateUtil.rangeToList(startDate, endDate, DateField.DAY_OF_YEAR);
        List<ScheduleDateVo> dateVos = Lists.newLinkedList();
        dateTimes.forEach(dateTime -> {
            List<SysScheduleInfo> schedules = Lists.newArrayList();
            if (CollUtil.isNotEmpty(scheduleInfos)) {
                scheduleInfos.forEach(scheduleInfo -> {
                    // 遍历当前用户所有的日程 在执行周期内 分散在每天的日程信息
                    if (DateUtil.isSameDay(dateTime, scheduleInfo.getCalendarTime())) {
                        schedules.add(scheduleInfo);
                    }
                });
            }
            // 按日程时间排序
            String dateStr = dateTime.toString(DatePattern.NORM_DATE_PATTERN);
            ScheduleDateVo dateVo = new ScheduleDateVo();
            dateVo.setDate(dateStr);
            List<SysScheduleInfo> list = schedules.stream().sorted(Comparator.comparing(v ->
                    DateUtil.format(v.getCalendarTime(), DatePattern.NORM_TIME_PATTERN))).toList();
            i18nConverter.convertData(list, SysScheduleInfo::getScheduleContentI18n,
                    SysScheduleInfo::setScheduleContent, UserLocaleContextHolder.getLocale().getLanguage());
            dateVo.setSchedules(list);
            dateVo.setHolidays(holidayMap.getOrDefault(dateStr, Lists.newArrayList()));
            dateVos.add(dateVo);
        });
        return BaseResult.ofSuccess(dateVos);
    }


    /**
     * 日程提醒逻辑
     * 执行逻辑：
     * 1、扫描所有租户的日程 过滤出最近时间需要提醒
     * 2、查询日程对应的提醒人员
     * 3、发送消息提醒
     */
    public String doScheduleRemind() {
        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        ////记录成功任务个数
        AtomicReference<Integer> totalTasks = new AtomicReference<>(0);
        AtomicReference<Integer> successTasks = new AtomicReference<>(0);
        // 查询当前时间需要提醒的所有日程
        List<SysScheduleExecute> scheduleExecutes = scheduleExecuteService.getNeedRemindSchedule();
        if (CollUtil.isNotEmpty(scheduleExecutes)) {
            // 按日程分组 分批执行
            Map<Long, List<SysScheduleExecute>> scheduleMap = scheduleExecutes.stream()
                    .collect(Collectors.groupingBy(SysScheduleExecute::getScheduleId));
            scheduleMap.forEach((scheduleId, sysScheduleExecutes) -> sysScheduleExecutes.forEach(schedule -> {
                StringBuilder stringBuilder = new StringBuilder();
                I18nParam i18nParam = null;
                if (schedule.getScheduleType() == 0) {
                    //参会：【日程提醒】您有即将逾期的【参会通知】日程：12月5日 14:00 【会议主题】请及时参会
                    stringBuilder.append(schedule.getScheduleContent());
                    i18nParam = schedule.getScheduleContentI18n();
                } else if (schedule.getScheduleType() == 1) {
                    String code = StringUtils.isNotBlank(schedule.getTargetCode()) ? schedule.getTargetCode() + " " : StringUtils.EMPTY;
                    String targetShowStr = StringUtils.isNotBlank(schedule.getTargetShowStr()) ? schedule.getTargetShowStr() + " " : StringUtils.EMPTY;
                    i18nParam = SysI18nParamUtil.getScheduleCrmInfo(code, targetShowStr);
                } else {
                    //活动：【日程提醒】您有即将逾期的【活动提醒】日程：12月5日 14:00 齐鹿产品部聚餐
//                    stringBuilder.append("【活动提醒】 日程： ")
//                            .append(DateUtil.format(schedule.getExecuteTime(), DatePattern.NORM_DATETIME_MINUTE_PATTERN))
//                            .append(" ")
//                            .append(schedule.getScheduleContent());
                    i18nParam = SysI18nParamUtil.getScheduleActivityInfo(schedule.getExecuteTime(), schedule.getScheduleContent());
                }
                log.info("scheduleId = {}, scheduleSubject= {}", scheduleId, stringBuilder);
                Object[] contentParams = {stringBuilder};
                if (Objects.nonNull(i18nParam)) {
                    contentParams = new Object[]{i18nParam};
                }
                MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
                List<Long> remindUserIds = schedule.getRemindUsers().stream().map(UserIdName::getUserId).toList();
                // 分批次执行 避免卡顿
                Lists.partition(remindUserIds, NumberConstants.ONE_HUNDRED).forEach(v -> {
                    MessagePushParam pushParam = new MessagePushParam();
                    pushParam.setToIds(v);
                    pushParam.setTenantId(schedule.getTenantId());
                    pushParam.setOrgId(schedule.getOrgId());
                    pushParam.setBodyParam(bodyParam);
                    if (schedule.getScheduleType() == 0) {
                        MessageJumpParamVo messageJumpParamVo = new MessageJumpParamVo();
                        SysScheduleInfo sysScheduleInfo = scheduleInfoMapper.selectTargetInfoByScheduleId(schedule.getScheduleId());
                        if (ObjectUtil.isNotNull(sysScheduleInfo)) {
                            messageJumpParamVo.setBillId(sysScheduleInfo.getTargetId());
                            messageJumpParamVo.setKeyword(sysScheduleInfo.getTargetCode());
                            messageJumpParamVo.setBillType(sysScheduleInfo.getTargetType());
                            messageJumpParamVo.setCreateBy(sysScheduleInfo.getCreateBy());
                        }
                        pushParam.setMessageJumpParamVos(CollUtil.newArrayList(messageJumpParamVo));
                        MessagePushUtil.asyncPushMessage(MessageKeyEnum.MEETING_REMINDER, pushParam);
                    } else if (Objects.equals(BizSourceBillTypeEnum.CLUE.getValue(), schedule.getTargetType())) {
                        MessageJumpParamVo messageJumpParamVo = new MessageJumpParamVo();
                        SysScheduleInfo sysScheduleInfo = scheduleInfoMapper.selectTargetInfoByScheduleId(schedule.getScheduleId());
                        if (ObjectUtil.isNotNull(sysScheduleInfo)) {
                            messageJumpParamVo.setBillId(sysScheduleInfo.getTargetId());
                            messageJumpParamVo.setKeyword(sysScheduleInfo.getTargetCode());
                            messageJumpParamVo.setBillType(sysScheduleInfo.getTargetType());
                            messageJumpParamVo.setCreateBy(sysScheduleInfo.getCreateBy());
                            // 日程类型 0会议通知 1客户跟进 2活动提醒
                            String scheduleType = sysScheduleInfo.getScheduleType().equals(NumberConstants.INTEGER_ZERO) ? "会议通知" :
                                    (sysScheduleInfo.getScheduleType().equals(NumberConstants.INTEGER_ONE) ? "客户跟进" : "活动提醒");
                            Object[] clueContentParam = {scheduleType, sysScheduleInfo.getTargetCode()};
                            MessageBodyParam messageBodyParam = new MessageBodyParam(clueContentParam);
                            pushParam.setBodyParam(messageBodyParam);
                        }
                        pushParam.setMessageJumpParamVos(CollUtil.newArrayList(messageJumpParamVo));
                        MessagePushUtil.asyncPushMessage(MessageKeyEnum.BO_CLUE_SCHEDULE_MSG, pushParam);
                    } else {
                        if (schedule.getScheduleType() == 1) {
                            MessageJumpParamVo messageJumpParamVo = new MessageJumpParamVo();
                            SysScheduleInfo sysScheduleInfo = scheduleInfoMapper.selectTargetInfoByScheduleId(schedule.getScheduleId());
                            if (ObjectUtil.isNotNull(sysScheduleInfo) && BizSourceBillTypeEnum.CUSTOMER.getValue().equals(sysScheduleInfo.getTargetType())) {
                                messageJumpParamVo.setBillId(sysScheduleInfo.getTargetId());
                                messageJumpParamVo.setKeyword(sysScheduleInfo.getTargetCode());
                                messageJumpParamVo.setBillType(sysScheduleInfo.getTargetType());
                                messageJumpParamVo.setCreateBy(sysScheduleInfo.getCreateBy());
                                pushParam.setMessageJumpParamVos(CollUtil.newArrayList(messageJumpParamVo));
                                MessagePushUtil.asyncPushMessage(MessageKeyEnum.SCHEDULE_CUSTOMER_REMIND_MSG, pushParam);
                            } else {
                                MessagePushUtil.asyncPushMessage(MessageKeyEnum.SCHEDULE_REMIND_MSG, pushParam);
                            }
                        } else {
                            MessagePushUtil.asyncPushMessage(MessageKeyEnum.SCHEDULE_REMIND_MSG, pushParam);
                        }
                    }
                });
                successTasks.getAndSet(successTasks.get() + 1);
            }));

            // 更新提醒状态
            List<Long> ids = scheduleExecutes.stream().map(SysScheduleExecute::getExecuteId).toList();
            scheduleExecuteService.updateExecuteStatus(ids, true);
        }

        //对已经逾期并且没有主动标记的日程设置为 已逾期
        scheduleUserService.updateExpirationSchedule();
        //返回XXL-JOB执行备注
        return StrUtil.format(xxlSuccessResponse, totalTasks, successTasks);
    }

    /**
     * 获取提前提醒时间枚举
     *
     * @return #{@link DownListVo}
     */
    public BaseResult<List<DownListVo>> getRemindTimeEnum() {
        List<DownListVo> list = new ArrayList<>();
        String lang = UserLocaleContextHolder.getLocale().getLanguage();
        for (ScheduleRemindTimeEnum keyEnum : ScheduleRemindTimeEnum.values()) {
            String value = LangEnum.localLanguage(lang) ? keyEnum.getDescription() : keyEnum.getEnDescription();
            DownListVo downListVo = new DownListVo((long) keyEnum.getMinuter(), value, null);
            list.add(downListVo);
        }
        return BaseResult.ofSuccess(list);
    }

    /**
     * 完成本人的日程，按现有提醒窗口刷新客户日程原因。
     *
     * @param id 日程 ID
     * @return 日程处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> accept(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SysScheduleUser sysScheduleUser = scheduleUserService.getBaseMapper()
                .selectOne(new LambdaQueryWrapper<SysScheduleUser>()
                        .eq(SysScheduleUser::getScheduleId, id)
                        .eq(SysScheduleUser::getUserId, user.getUserId()));
        if (ObjectUtil.isNotNull(sysScheduleUser)) {
            sysScheduleUser.setUserScheduleStatus(1);
            scheduleUserService.updateById(sysScheduleUser);
            SysScheduleInfo schedule = scheduleInfoMapper.queryById(id);
            if (schedule != null && Objects.equals(schedule.getTargetType(), BizSourceBillTypeEnum.CUSTOMER.getValue())) {
                crmFollowedUpCommonService.refreshScheduleFollowupItems(user.getOrgId(), user.getTenantId(),
                        List.of(id), customerIds(List.of(schedule)));
                handlerCustomerEsRefresh(List.of(schedule));
                log.debug("客户日程完成后已刷新提醒，scheduleId={}, userId={}", id, user.getUserId());
            }
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 客户日程分页查询 按数据权限过滤
     *
     * @param pageVo #{@link CustomerSysScheduleReqVo}
     * @return #{@link CustomerSysScheduleVo}
     */
    public BaseResult<Page<CustomerSysScheduleVo>> getCustomerSysScheduleVo(CustomerSysScheduleReqVo pageVo) {
        // 默认排序为开始时间升序
        if (StringUtils.isBlank(pageVo.getExecuteTimeSort()) && StringUtils.isBlank(pageVo.getCreateTimeSort())) {
            pageVo.setExecuteTimeSort(SortTypeEnum.ASC.getDesc().toLowerCase());
            pageVo.setStartDate(DateUtil.beginOfDay(new Date()));
        }
        Page<CustomerSysScheduleReqVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<CustomerSysScheduleVo> crmCustomerListVoPage = baseMapper.customerSysSchedulePage(page, pageVo);
        return BaseResult.ofSuccess(crmCustomerListVoPage);
    }

    public void updateScheduleNotRemind(Long targetId, Integer targetType) {
        update(new LambdaUpdateWrapper<SysScheduleInfo>()
                .set(SysScheduleInfo::getIsRemind, Boolean.FALSE)
                .eq(SysScheduleInfo::getTargetId, targetId)
                .eq(SysScheduleInfo::getTargetType, targetType));

    }

    public void updateScheduleBeRemind(Long targetId, Integer targetType) {
        update(new LambdaUpdateWrapper<SysScheduleInfo>()
                .set(SysScheduleInfo::getIsRemind, Boolean.TRUE)
                .eq(SysScheduleInfo::getTargetId, targetId)
                .eq(SysScheduleInfo::getTargetType, targetType));

    }

    /**
     * 通过目标信息修改 用户是否需要日程提醒
     *
     * @param targetId
     * @param targetType
     * @param userId
     * @param needRemind 是否需要提醒 True 需要， False 不需要
     */
    public void updateUserSelfScheduleStatus(Long targetId, Integer targetType, Long userId, Boolean needRemind) {
        List<SysScheduleInfo> sysScheduleInfos = baseMapper.selectList(new LambdaQueryWrapper<SysScheduleInfo>()
                .eq(SysScheduleInfo::getTargetId, targetId)
                .eq(SysScheduleInfo::getTargetType, targetType));
        if (CollUtil.isNotEmpty(sysScheduleInfos)) {
            List<Long> scheduleIds = sysScheduleInfos.stream().map(SysScheduleInfo::getScheduleId).toList();
            scheduleUserService.updateUserSelfScheduleStatus(scheduleIds, userId, needRemind);
        }
    }

    /**
     * 设置对应日程信息为不提醒
     *
     * @param targetIds  目标ids
     * @param targetType 目标类型
     */
    public void setScheduleInfoRemindedByTargetIds(List<Long> targetIds, Integer targetType) {
        update(new LambdaUpdateWrapper<SysScheduleInfo>().set(SysScheduleInfo::getIsRemind, Boolean.FALSE)
                .in(SysScheduleInfo::getTargetId, targetIds)
                .eq(SysScheduleInfo::getTargetType, targetType));
    }

    public Long getScheduleCount(CustomerSysScheduleReqVo pageVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        pageVo.setUserId(user.getUserId());
        pageVo.setOrgId(user.getOrgId());
        return baseMapper.getScheduleCount(pageVo);
    }

    /**
     * 取得新旧日程涉及的客户，用于原提醒回算。
     */
    private List<Long> customerIds(List<SysScheduleInfo> schedules) {
        return schedules.stream().filter(Objects::nonNull)
                .filter(schedule -> Objects.equals(schedule.getTargetType(), BizSourceBillTypeEnum.CUSTOMER.getValue()))
                .map(SysScheduleInfo::getTargetId).filter(Objects::nonNull).distinct().toList();
    }

    /**
     * 消息发布
     *
     * @param scheduleInfo 日程信息
     */
    private void publishSchedule(SysScheduleInfo scheduleInfo) {
        // 不提醒不进行消息提示
        if (Objects.isNull(scheduleInfo.getAssociatedId()) || Objects.isNull(scheduleInfo.getScheduleSource())) {
            return;
        }
        if (ScheduleSourceEnum.CUSTOMER.getType() == scheduleInfo.getScheduleSource()) {
            Set<UserIdName> remindUsers = scheduleInfo.getRemindUsers();
            List<Long> userIds = remindUsers.stream().map(UserIdName::getUserId).collect(Collectors.toList());
            SysScheduleCrmInfoMsgVo msgVo = new SysScheduleCrmInfoMsgVo();
            msgVo.setTenantId(scheduleInfo.getTenantId());
            msgVo.setOrgId(scheduleInfo.getOrgId());
            msgVo.setScheduleId(scheduleInfo.getScheduleId());
            msgVo.setTargetId(scheduleInfo.getTargetId());
            Date calendarTime = DateUtils.addDays(scheduleInfo.getCalendarTime(), NumberConstants.MINUS_ONE);
            msgVo.setCalendarTime(calendarTime);
            msgVo.setUserIds(userIds);
            msgVo.setMsgId(IdWorker.getId());
            msgVo.setUpdateTime(scheduleInfo.getUpdateTime());
            sysDelayMessageService.sendDelayMessageByMessage(SystemConstants.SYSTEM_TAG_DELAY_CRM_SCHEDULE_FOLLOW_UP, msgVo, calendarTime);
        }
    }

    public void deleteConferenceScheduleInfo(List<Long> ids) {
        List<SysScheduleInfo> sysScheduleInfos = baseMapper.selectList(new LambdaQueryWrapper<>(SysScheduleInfo.class)
                .eq(SysScheduleInfo::getBusinessType, BizSourceBillTypeEnum.CONFERENCE.getValue())
                .in(SysScheduleInfo::getBusinessId, ids));

        if (CollUtil.isNotEmpty(sysScheduleInfos)) {
            List<Long> scheduleIds = sysScheduleInfos.stream().map(SysScheduleInfo::getScheduleId).toList();
            // 删除日程以及参与人员关联数据
            scheduleUserService.deleteScheduleUserRel(scheduleIds);
            // 删除日程执行计划
            scheduleExecuteService.deleteExecutePlanByScheduleId(scheduleIds);
            // 删除日程数据
            baseMapper.deleteBatchIds(scheduleIds);
        }
    }

    /**
     * 删除考勤确认撤回版本对应的未完成日程及其执行计划。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAttendanceConfirmScheduleInfo(Long scheduleId, Long orgId) {
        SysScheduleInfo schedule = baseMapper.selectById(scheduleId);
        if (schedule == null || !Objects.equals(schedule.getOrgId(), orgId)
                || !Objects.equals(schedule.getBusinessType(), BizSourceBillTypeEnum.ATTENDANCE_CONFIRM.getValue())) {
            return;
        }
        Long incomplete = scheduleUserService.getBaseMapper().selectCount(new LambdaQueryWrapper<SysScheduleUser>()
                .eq(SysScheduleUser::getScheduleId, scheduleId)
                .eq(SysScheduleUser::getUserScheduleStatus, 0));
        if (incomplete == null || incomplete == 0) {
            return;
        }
        List<Long> ids = List.of(scheduleId);
        scheduleUserService.deleteScheduleUserRel(ids);
        scheduleExecuteService.deleteExecutePlanByScheduleId(ids);
        baseMapper.deleteBatchIds(ids);
    }
}
