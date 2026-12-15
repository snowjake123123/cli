package com.huake.erp.schedule.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.job.entity.XxlJobInfo;
import com.huake.erp.job.enums.GlueTypeEnum;
import com.huake.erp.job.enums.XxlJobExecutorBlockStrategyEnum;
import com.huake.erp.job.enums.XxlJobExecutorRouteStrategyEnum;
import com.huake.erp.job.enums.XxlJobMisfireStrategyEnum;
import com.huake.erp.job.enums.XxlJobScheduleTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.ScheduleEndTypeEnum;
import com.huake.erp.model.base.enums.ScheduleObjTypeEnum;
import com.huake.erp.model.base.enums.ScheduleTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.ScheduleErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.schedule.dao.SysScheduleRuleMapper;
import com.huake.erp.schedule.entity.SysScheduleExecuteLog;
import com.huake.erp.schedule.util.CronGeneratorUtil;
import com.huake.erp.schedule.vo.CustomScheduleRuleVo;
import com.huake.erp.schedule.vo.ScheduleExecutorParamVo;
import com.huake.erp.schedule.vo.ScheduleJobVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 周期规则服务
 *
 * @author lwk
 * @date 2024/10/07
 */
@Slf4j
@Service
public class SysScheduleRuleService extends ServiceImpl<SysScheduleRuleMapper, SysScheduleRule> {

    @Resource
    private SysScheduleExecuteLogService scheduleExecuteLogService;
    @Resource
    private XxlJobInfoService xxlJobInfoService;
    @Value("${huake.erp.schedule.groupId:3}")
    private Integer groupId;

    /**
     * 添加周期规则
     *
     * @param sysScheduleRule 周期规则
     * @return {@link BaseResult }<{@link SysScheduleRule }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysScheduleRule> insert(SysScheduleRule sysScheduleRule) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Date now = new Date();
        SysScheduleRule save = save(sysScheduleRule, now, user.getOrgId());
        return BaseResult.ofSuccess(save);
    }

    @Transactional(rollbackFor = Exception.class)
    public SysScheduleRule save(SysScheduleRule sysScheduleRule, Date now, Long orgId) {
        BaseResult<ErrorCodeModel> checkResult = check(sysScheduleRule);
        if (!checkResult.isSuccess()) {
            throw new ServiceException(checkResult.getData());
        }
        sysScheduleRule.setScheduleId(IdWorker.getId());
        sysScheduleRule.setOrgId(orgId);
        sysScheduleRule.setValid(1);
        this.baseMapper.insert(sysScheduleRule);
        // 生成当天的任务
        Integer jobId = generateTodayJob(sysScheduleRule, now);
        if (Objects.nonNull(jobId)) {
            updateScheduleLastJobId(sysScheduleRule.getScheduleId(), jobId);
        }
        return sysScheduleRule;
    }

    public Integer generateTodayJob(SysScheduleRule sysScheduleRule, Date now) {
        // 1.判断当天是否需要执行
        if (getExecuteScheduleRule(sysScheduleRule, now)) {
            // 2.组装待执行任务
            XxlJobInfo xxlJobInfo = convertXxlJobInfo(sysScheduleRule, groupId, now);
            // 3.批量插入待执行任务
            xxlJobInfoService.insert(xxlJobInfo);
            return xxlJobInfo.getId();
        }
        return null;
    }


    /**
     * 通过主键id查询周期规则详情
     *
     * @param id 周期规则id
     * @return {@link BaseResult }<{@link SysScheduleRule }>
     */
    public BaseResult<SysScheduleRule> getSysScheduleRuleById(Long id) {
        return BaseResult.ofSuccess(selectOneById(id));
    }

    /**
     * 查询单个周期规则
     *
     * @param id 周期规则id
     * @return {@link SysScheduleRule }
     */
    public SysScheduleRule selectOneById(Long id) {
        if (Objects.isNull(id)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return baseMapper.selectById(id);
    }

    /**
     * 更新周期的最新任务id
     *
     * @param scheduleId 周期id
     * @param jobId      任务id
     * @return int
     */
    public int updateScheduleLastJobId(Long scheduleId, Integer jobId) {
        LambdaUpdateWrapper<SysScheduleRule> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysScheduleRule::getScheduleId, scheduleId);
        updateWrapper.set(SysScheduleRule::getLastJobId, jobId);
        return baseMapper.update(updateWrapper);
    }

    /**
     * 批量更新周期的最新任务id
     *
     * @param scheduleJobVos 周期id和任务id的对应vo
     * @return int
     */
    public void batchUpdateScheduleLastJobId(List<ScheduleJobVo> scheduleJobVos) {
        baseMapper.batchUpdateLastJobId(scheduleJobVos);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysScheduleRule> updateSysScheduleRuleById(SysScheduleRule sysScheduleRule) {
        Long scheduleId = sysScheduleRule.getScheduleId();
        SysScheduleRule existSysScheduleRule = getById(scheduleId);
        if (Objects.isNull(existSysScheduleRule)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 先删除后重新新增
        deleteByIds(Lists.newArrayList(scheduleId));
        Date now = new Date();
        // 保存
        save(sysScheduleRule, now, existSysScheduleRule.getOrgId());
        return BaseResult.ofSuccess(sysScheduleRule);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean enableOrDisable(Long objectId, Integer enable, Long orgId) {
        List<SysScheduleRule> sysScheduleRules = getByObjectId(objectId, orgId);
        if (CollUtil.isEmpty(sysScheduleRules)) {
            return false;
        }
        if (!EnableDisableEnum.checkValue(enable)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SysScheduleRule sysScheduleRule = sysScheduleRules.get(0);
        // 删除原来的最后任务
        if (Objects.nonNull(sysScheduleRule.getLastJobId())) {
            xxlJobInfoService.delete(sysScheduleRule.getLastJobId());
        }
        // 启用，重新生成待执行任务
        if (EnableDisableEnum.ENABLE.getValue() == enable) {
            // 启用，重新生成待执行任务
            Integer jobId = generateTodayJob(sysScheduleRule, new Date());
            if (Objects.nonNull(jobId)) {
                sysScheduleRule.setLastJobId(jobId);
            }
        } else if (EnableDisableEnum.DISABLE.getValue() == enable) {
            // 禁用，删除清空关联的任务
            sysScheduleRule.setLastJobId(null);
        }
        sysScheduleRule.setEnable(enable);
        return updateById(sysScheduleRule);
    }

    /**
     * 根据业务id集合批量删除周期规则
     *
     * @param objectIds 业务id集合
     * @param orgId     组织id
     * @return {@link BaseResult }<{@link Integer }>
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer deleteByObjectIds(List<Long> objectIds, Long orgId) {
        return deleteByObjectIds(objectIds, null, orgId);
    }


    /**
     * 根据业务id集合批量删除周期规则
     *
     * @param objectIds           业务id集合
     * @param scheduleObjTypeEnum 业务类型
     * @param orgId               组织id
     * @return {@link BaseResult }<{@link Integer }>
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer deleteByObjectIds(List<Long> objectIds, ScheduleObjTypeEnum scheduleObjTypeEnum, Long orgId) {
        if (CollUtil.isEmpty(objectIds)) {
            throw new ServiceException(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        if (Objects.nonNull(scheduleObjTypeEnum) && ScheduleObjTypeEnum.check(scheduleObjTypeEnum)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return baseMapper.deleteBatchObjectIds(objectIds, Objects.nonNull(scheduleObjTypeEnum) ? scheduleObjTypeEnum.getObjType() : null, orgId);
    }


    /**
     * 根据周期规则id集合批量删除周期规则
     *
     * @param ids 周期规则id集合
     * @return {@link BaseResult }<{@link Integer }>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<SysScheduleRule> sysScheduleRules = listByIds(ids);
        if (CollUtil.isEmpty(sysScheduleRules)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 删除最新的任务
        List<Integer> jobIds = sysScheduleRules.stream().map(SysScheduleRule::getLastJobId).filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(jobIds)) {
            xxlJobInfoService.batchDelete(jobIds);
        }
        return BaseResult.ofSuccess(baseMapper.deleteByIds(ids));
    }

    /**
     * 通过业务id查询周期规则
     *
     * @param objectId 业务id
     * @return {@link BaseResult }<{@link SysScheduleRule }>
     */
    public List<SysScheduleRule> getByObjectId(Long objectId, Long orgId) {
        return getSysScheduleByObjectId(objectId, null, orgId);
    }

    /**
     * 通过业务id集合查询周期规则
     *
     * @param objectIds           业务id集合
     * @param scheduleObjTypeEnum 业务类型
     * @param orgId               组织id
     * @return {@link SysScheduleRule }
     */
    public List<SysScheduleRule> getSysScheduleByObjectIds(List<Long> objectIds, ScheduleObjTypeEnum scheduleObjTypeEnum, Long orgId) {
        if (CollUtil.isEmpty(objectIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Objects.nonNull(scheduleObjTypeEnum) && ScheduleObjTypeEnum.check(scheduleObjTypeEnum)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        LambdaQueryWrapper<SysScheduleRule> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(SysScheduleRule::getObjectId, objectIds)
                .eq(SysScheduleRule::getOrgId, orgId);
        if (Objects.nonNull(scheduleObjTypeEnum)) {
            queryWrapper.eq(SysScheduleRule::getObjectType, scheduleObjTypeEnum.getObjType());
        }
        return baseMapper.selectList(queryWrapper);
    }

    /**
     * 通过业务id查询周期规则
     *
     * @param objectId            业务id
     * @param scheduleObjTypeEnum 业务类型
     * @param orgId               组织id
     * @return {@link SysScheduleRule }
     */
    public List<SysScheduleRule> getSysScheduleByObjectId(Long objectId, ScheduleObjTypeEnum scheduleObjTypeEnum, Long orgId) {
        return getSysScheduleByObjectIds(Lists.newArrayList(objectId), scheduleObjTypeEnum, orgId);
    }

    /**
     * 查询所有有效的周期规则
     *
     * @return {@link List }<{@link SysScheduleRule }>
     */
    public List<SysScheduleRule> selectValidScheduleRule() {
        return baseMapper.selectValidScheduleRule();
    }

    public BaseResult<ErrorCodeModel> check(SysScheduleRule scheduleRule) {
        if (Objects.isNull(scheduleRule.getTriggerTime())) {
            return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_TRIGGER_TIME_NULL);
        }
        if (Objects.isNull(scheduleRule.getScheduleType())) {
            return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_TYPE_NULL);
        }
        // 自定义的规则
        if (scheduleRule.getScheduleType() != 0) {
            Integer scheduleEndType = scheduleRule.getScheduleEndType();
            if (Objects.isNull(scheduleEndType)) {
                return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_END_TYPE_NULL);
            }
            if (scheduleEndType.equals(ScheduleEndTypeEnum.LIMIT.getValue())) {
                if (Objects.isNull(scheduleRule.getLimitCount())) {
                    return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_LIMIT_COUNT_NULL);
                }
            }
            if (scheduleEndType.equals(ScheduleEndTypeEnum.END.getValue())) {
                if (Objects.isNull(scheduleRule.getScheduleEndTime())) {
                    return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_END_TIME_NULL);
                }
            }
            String customRule = scheduleRule.getCustomRule();
            if (StrUtil.isBlank(customRule)) {
                return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_NULL);
            }
            CustomScheduleRuleVo customScheduleRuleVo = JSON.parseObject(customRule, CustomScheduleRuleVo.class);
            if (Objects.isNull(customScheduleRuleVo.getFrequency())) {
                return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_FREQUENCY_NULL);
            }
            if (Objects.isNull(customScheduleRuleVo.getInterval())) {
                return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_INTERVAL_NULL);
            }
            if (customScheduleRuleVo.getFrequency() == 2) {
                if (Objects.isNull(customScheduleRuleVo.getDaysOfWeek())) {
                    return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_WEEK_NULL);
                }
            }
            if (customScheduleRuleVo.getFrequency() == 3) {
                if (Objects.isNull(customScheduleRuleVo.getDaysOfWeek()) && Objects.isNull(customScheduleRuleVo.getWhichNumber())) {
                    return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_MONTH_NULL);
                }
            }
            if (customScheduleRuleVo.getFrequency() == 4) {
                if (Objects.isNull(customScheduleRuleVo.getDaysOfYear())) {
                    return BaseResult.ofFail(ScheduleErrorCode.SCHEDULE_CUSTOM_RULE_YEAR_NULL);
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 更新无效的周期规则
     *
     * @param invalidScheduleRules 无效的周期规则
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateInvalidScheduleRules(List<SysScheduleRule> invalidScheduleRules) {
        List<SysScheduleRule> list = invalidScheduleRules.stream().peek(sysScheduleRule -> sysScheduleRule.setValid(0)).toList();
        baseMapper.updateBatchValid(list);
    }

    /**
     * 批量获取待执行的周期规则并更新失效的周期规则
     *
     * @param sysScheduleRule 周期规则
     * @param now             当前时间
     * @return {@link List }<{@link SysScheduleRule }>
     */
    public boolean getExecuteScheduleRule(SysScheduleRule sysScheduleRule, Date now) {
        if (Objects.isNull(sysScheduleRule)) {
            return false;
        }
        // 解析时区
        String timeZoneCode = sysScheduleRule.getTimeZoneCode();
        ZoneId zoneId = StrUtil.isEmpty(timeZoneCode) ? ZoneId.systemDefault() : ZoneId.of(timeZoneCode);
        // 当天时间
        ZonedDateTime nowZoneDateTime = now.toInstant().atZone(zoneId);
        LocalDate nowLocalDate = nowZoneDateTime.toLocalDate();
        LocalDateTime nowLocalDateTime = nowZoneDateTime.toLocalDateTime();
        // 触发时间
        Date triggerTime = sysScheduleRule.getTriggerTime();
        ZonedDateTime triggerZonedDateTime = triggerTime.toInstant().atZone(zoneId);
        LocalDate triggerDate = triggerZonedDateTime.toLocalDate();
        // 不重复的周期规则
        if (sysScheduleRule.getScheduleType().equals(ScheduleTypeEnum.NO.getValue())) {
            if (triggerZonedDateTime.isBefore(nowZoneDateTime)) {
                return false;
            } else if (triggerDate.isEqual(nowLocalDate)) {
                return true;
            }
        } else {
            // 1.判断规则的有效性
            if (sysScheduleRule.getScheduleEndType().equals(ScheduleEndTypeEnum.END.getValue())) {
                // 周期结束时间
                Date scheduleEndTime = sysScheduleRule.getScheduleEndTime();
                LocalDateTime scheduleEndDateTime = scheduleEndTime.toInstant().atZone(zoneId).toLocalDateTime();
                if (scheduleEndDateTime.isBefore(nowLocalDateTime)) {
                    return false;
                }
            }
            // 2.判断规则是否已经达到限定次数
            if (Objects.nonNull(sysScheduleRule.getScheduleId()) && sysScheduleRule.getScheduleEndType().equals(ScheduleEndTypeEnum.LIMIT.getValue())) {
                // 统计限制次数周期规则的次数
                Map<Long, Map<Long, Long>> limitMap = scheduleExecuteLogService.selectLimitedCount(Lists.newArrayList(sysScheduleRule.getScheduleId()));
                if (limitMap.containsKey(sysScheduleRule.getScheduleId()) &&
                        limitMap.get(sysScheduleRule.getScheduleId()).get("schedule_id").intValue() >= sysScheduleRule.getLimitCount()) {
                    return false;
                }
            }
        }
        // 3.判断规则是否需要今天执行
        return shouldTriggerToday(sysScheduleRule.getCustomRule(), triggerDate, nowLocalDate);
    }

    /**
     * 插入执行记录
     *
     * @param executorParamVo 任务参数
     * @return int
     */
    public int insertScheduleExecuteLog(ScheduleExecutorParamVo executorParamVo) {
        SysScheduleExecuteLog sysScheduleExecuteLog = new SysScheduleExecuteLog();
        sysScheduleExecuteLog.setScheduleId(executorParamVo.getScheduleId());
        sysScheduleExecuteLog.setExecuteTime(executorParamVo.getTriggerTime());
        return scheduleExecuteLogService.getBaseMapper().insert(sysScheduleExecuteLog);
    }

    /**
     * 批量获取待执行的周期规则并更新失效的周期规则
     *
     * @param sysScheduleRules 周期规则
     * @param now              当前时间
     * @return {@link List }<{@link SysScheduleRule }>
     */
    public List<SysScheduleRule> getInvalidScheduleRules(List<SysScheduleRule> sysScheduleRules, Date now) {
        if (CollUtil.isEmpty(sysScheduleRules)) {
            return Collections.emptyList();
        }
        // 无效的周期规则
        List<SysScheduleRule> invalidScheduleRules = new ArrayList<>();
        // 限制次数的周期规则
        List<Long> limitScheduleRuleIds = sysScheduleRules.stream()
                .filter(sysScheduleRule -> Objects.nonNull(sysScheduleRule.getScheduleEndType()) &&
                        sysScheduleRule.getScheduleEndType().equals(ScheduleEndTypeEnum.LIMIT.getValue()))
                .map(SysScheduleRule::getScheduleId).toList();
        // 统计限制次数周期规则的次数
        Map<Long, Map<Long, Long>> limitMap = scheduleExecuteLogService.selectLimitedCount(limitScheduleRuleIds);
        for (SysScheduleRule sysScheduleRule : sysScheduleRules) {
            // 解析时区
            String timeZoneCode = sysScheduleRule.getTimeZoneCode();
            ZoneId zoneId = StrUtil.isEmpty(timeZoneCode) ? ZoneId.systemDefault() : ZoneId.of(timeZoneCode);
            ZonedDateTime nowZoneDateTime = now.toInstant().atZone(zoneId);
            ZonedDateTime tomorrowZoneDateTime = nowZoneDateTime.plusDays(1);
            LocalDate tomorrowDate = tomorrowZoneDateTime.toLocalDate();
            ZonedDateTime tomorrowStart = tomorrowZoneDateTime.truncatedTo(ChronoUnit.DAYS);
            // 触发时间
            Date triggerTime = sysScheduleRule.getTriggerTime();
            ZonedDateTime triggerZonedDateTime = triggerTime.toInstant().atZone(zoneId);
            LocalTime triggerLocalTime = triggerZonedDateTime.toLocalTime();
            // 计算明天的触发时间
            LocalDateTime tomorrowTriggerTime = LocalDateTime.of(tomorrowDate, triggerLocalTime);
            // 不重复的周期规则
            if (sysScheduleRule.getScheduleType().equals(ScheduleTypeEnum.NO.getValue())) {
                if (triggerZonedDateTime.isBefore(tomorrowStart)) {
                    invalidScheduleRules.add(sysScheduleRule);
                }
            } else {
                // 1.判断规则的有效性
                if (sysScheduleRule.getScheduleEndType().equals(ScheduleEndTypeEnum.END.getValue())) {
                    // 周期结束时间
                    Date scheduleEndTime = sysScheduleRule.getScheduleEndTime();
                    LocalDateTime scheduleEndDateTime = scheduleEndTime.toInstant().atZone(zoneId).toLocalDateTime();
                    if (scheduleEndDateTime.isBefore(tomorrowTriggerTime)) {
                        invalidScheduleRules.add(sysScheduleRule);
                    }
                } else if (sysScheduleRule.getScheduleEndType().equals(ScheduleEndTypeEnum.LIMIT.getValue())) {
                    // 2.判断规则是否已经达到限定次数
                    if (limitMap.containsKey(sysScheduleRule.getScheduleId()) &&
                            limitMap.get(sysScheduleRule.getScheduleId()).get("schedule_id").intValue() >= sysScheduleRule.getLimitCount()) {
                        invalidScheduleRules.add(sysScheduleRule);
                    }
                }
            }
        }
        if (CollUtil.isNotEmpty(invalidScheduleRules)) {
            updateInvalidScheduleRules(invalidScheduleRules);
        }
        return invalidScheduleRules;
    }


    /**
     * 批量判断是否需要执行
     *
     * @param sysScheduleRules 规则周期列表
     * @param now              当前时间
     * @return {@link List }<{@link SysScheduleRule }>
     */
    public List<SysScheduleRule> batchShouldTriggerToday(List<SysScheduleRule> sysScheduleRules, Date now) {
        List<SysScheduleRule> executorySysScheduleRules = new ArrayList<>();
        if (CollUtil.isEmpty(sysScheduleRules)) {
            return executorySysScheduleRules;
        }
        for (SysScheduleRule sysScheduleRule : sysScheduleRules) {
            // 解析时区
            String timeZoneCode = sysScheduleRule.getTimeZoneCode();
            ZoneId zoneId = StrUtil.isEmpty(timeZoneCode) ? ZoneId.systemDefault() : ZoneId.of(timeZoneCode);
            ZonedDateTime nowZoneDateTime = now.toInstant().atZone(zoneId);
            ZonedDateTime tomorrowZoneDateTime = nowZoneDateTime.plusDays(1);
            LocalDate tomorrowDate = tomorrowZoneDateTime.toLocalDate();
            // 触发时间
            Date triggerTime = sysScheduleRule.getTriggerTime();
            ZonedDateTime triggerZonedDateTime = triggerTime.toInstant().atZone(zoneId);
            LocalDate triggerDate = triggerZonedDateTime.toLocalDate();
            if (sysScheduleRule.getScheduleType().equals(ScheduleTypeEnum.NO.getValue())) {
                if (triggerDate.isEqual(tomorrowDate)) {
                    // 如果触发时间是明天
                    executorySysScheduleRules.add(sysScheduleRule);
                }
            } else {
                if (shouldTriggerToday(sysScheduleRule.getCustomRule(), triggerDate, tomorrowDate)) {
                    executorySysScheduleRules.add(sysScheduleRule);
                }
            }
        }
        return executorySysScheduleRules;
    }

    /**
     * 是否需要今天触发
     *
     * @param customRule  自定义周期规则
     * @param triggerDate 触发日期
     * @param today       今天的日期
     * @return boolean
     */
    public boolean shouldTriggerToday(String customRule, LocalDate triggerDate, LocalDate today) {
        if (StrUtil.isBlank(customRule)) {
            return false;
        }
        CustomScheduleRuleVo customScheduleRuleVo = JSON.parseObject(customRule, CustomScheduleRuleVo.class);
        // 获取基础日期信息
        long daysBetween = ChronoUnit.DAYS.between(triggerDate, today);
        long weeksBetween = ChronoUnit.WEEKS.between(triggerDate, today);
        long monthsBetween = ChronoUnit.MONTHS.between(triggerDate, today);
        long yearsBetween = ChronoUnit.YEARS.between(triggerDate, today);
        DayOfWeek currentDayOfWeek = today.getDayOfWeek();
        int currentDayOfMonth = today.getDayOfMonth();
        Integer interval = customScheduleRuleVo.getInterval();
        // 重复频率（如 1天、2周、3月、4年）
        switch (customScheduleRuleVo.getFrequency()) {
            case 1:
                return daysBetween % interval == 0;
            case 2:
                return weeksBetween % interval == 0 && customScheduleRuleVo.getDaysOfWeek().contains(currentDayOfWeek.getValue());
            case 3:
                if (CollUtil.isEmpty(customScheduleRuleVo.getDaysOfWeek())) {
                    // 按照月份的第几天
                    return monthsBetween % interval == 0 && currentDayOfMonth == customScheduleRuleVo.getWhichNumber();
                } else {
                    // 按照月份的第几个星期几
                    return weeksBetween % interval == 0 &&
                            isNthWeekdayOfMonth(today, customScheduleRuleVo.getDaysOfWeek(), customScheduleRuleVo.getWhichNumber());
                }
            case 4:
                String[] parts = customScheduleRuleVo.getDaysOfYear().split("-");
                int month = Integer.parseInt(parts[0]);
                int day = Integer.parseInt(parts[1]);
                return yearsBetween % interval == 0 && today.getMonthValue() == month && currentDayOfMonth == day;
            default:
                log.error("未知的重复频率,错误数据: {}", customScheduleRuleVo);
                return false;
        }
    }

    /**
     * 判断今天是否是某个月中的第几个星期几
     *
     * @param today       今天日期
     * @param daysOfWeek  星期几
     * @param whichNumber 第几个
     * @return boolean
     */
    public boolean isNthWeekdayOfMonth(LocalDate today, List<Integer> daysOfWeek, int whichNumber) {
        // 星期几
        int dayOfWeek = today.getDayOfWeek().getValue();
        if (daysOfWeek.contains(dayOfWeek)) {
            // 当前月的第一天
            LocalDate firstDayOfMonth = today.withDayOfMonth(1);
            // 当前月的第一天是星期几
            int firstDayOfWeek = firstDayOfMonth.getDayOfWeek().getValue();
            // 计算偏移量
            int offset = (dayOfWeek - firstDayOfWeek + 7) % 7;
            // 计算第n个星期几的日期
            LocalDate nthWeekday = firstDayOfMonth.plusDays(offset + (whichNumber - 1) * 7L);
            return today.equals(nthWeekday);
        }
        return false;
    }

    /**
     * 转换周期规则为xxl-job任务信息
     *
     * @param executeScheduleRule 执行中的周期规则
     * @param jobGroupId          任务组id
     * @param nowDate             当前时间
     * @return {@link List }<{@link XxlJobInfo }>
     */
    public Map<Long, XxlJobInfo> convertXxlJobInfos(List<SysScheduleRule> executeScheduleRule, Integer jobGroupId, Date nowDate) {
        if (CollUtil.isEmpty(executeScheduleRule)) {
            return Collections.emptyMap();
        }
        Map<Long, XxlJobInfo> xxlJobInfos = new HashMap<>();
        for (SysScheduleRule sysScheduleRule : executeScheduleRule) {
            XxlJobInfo xxlJobInfo = convertXxlJobInfo(sysScheduleRule, jobGroupId, nowDate);
            xxlJobInfos.put(sysScheduleRule.getScheduleId(), xxlJobInfo);
        }
        return xxlJobInfos;
    }

    /**
     * 转换周期规则为xxl-job任务信息
     *
     * @param sysScheduleRule 执行中的周期规则
     * @param jobGroupId      任务组id
     * @param nowDate         当前时间
     * @return {@link List }<{@link XxlJobInfo }>
     */
    public XxlJobInfo convertXxlJobInfo(SysScheduleRule sysScheduleRule, Integer jobGroupId, Date nowDate) {
        // 解析触发时间
        String timeZoneCode = sysScheduleRule.getTimeZoneCode();
        ZoneId zoneId = StrUtil.isEmpty(timeZoneCode) ? ZoneId.systemDefault() : ZoneId.of(timeZoneCode);
        Date triggerTime = sysScheduleRule.getTriggerTime();
        ZonedDateTime triggerZoneDateTime = triggerTime.toInstant().atZone(zoneId);
        LocalDateTime triggerDateTime = triggerZoneDateTime.toLocalDateTime();
        LocalTime triggerLocalTime = triggerDateTime.toLocalTime();
        ZonedDateTime nowZoneDateTime = nowDate.toInstant().atZone(zoneId);
        LocalDate nowLocalDate = nowZoneDateTime.toLocalDate();
        // 获取当天触发时间
        Date todayTriggerTime = buildTodayTriggerTime(nowLocalDate, triggerLocalTime, zoneId);
        XxlJobInfo xxlJobInfo = new XxlJobInfo();
        xxlJobInfo.setJobGroup(jobGroupId);
        String objectName = ScheduleObjTypeEnum.parseValue(sysScheduleRule.getObjectType());
        xxlJobInfo.setJobDesc(String.join("_", objectName, sysScheduleRule.getScheduleName(), DateUtil.format(todayTriggerTime, DatePattern.PURE_DATETIME_PATTERN)));
        Date date = new Date();
        xxlJobInfo.setAddTime(date);
        xxlJobInfo.setUpdateTime(date);
        xxlJobInfo.setGlueUpdatetime(date);
        xxlJobInfo.setAuthor("系统周期组件");
        // 调度类型
        xxlJobInfo.setScheduleType(XxlJobScheduleTypeEnum.CRON.name());
        xxlJobInfo.setScheduleConf(CronGeneratorUtil.generateCronExpression(LocalDateTime.of(nowLocalDate, triggerLocalTime)));
        // 调度过期策略
        xxlJobInfo.setMisfireStrategy(XxlJobMisfireStrategyEnum.DO_NOTHING.name());
        // 执行器路由策略
        xxlJobInfo.setExecutorRouteStrategy(XxlJobExecutorRouteStrategyEnum.FIRST.name());
        // 执行器，任务Handler名称
        xxlJobInfo.setExecutorHandler("scheduleCommonHandler");
        // 执行器，任务参数
        ScheduleExecutorParamVo executorParamVo = new ScheduleExecutorParamVo();
        executorParamVo.setScheduleId(sysScheduleRule.getScheduleId());
        executorParamVo.setObjectId(sysScheduleRule.getObjectId());
        executorParamVo.setObjectType(sysScheduleRule.getObjectType());
        executorParamVo.setTriggerTime(todayTriggerTime);
        executorParamVo.setScheduleEndType(sysScheduleRule.getScheduleEndType());
        String executorParamStr = JSON.toJSONString(executorParamVo);
        xxlJobInfo.setExecutorParam(executorParamStr);
        // 阻塞处理策略
        xxlJobInfo.setExecutorBlockStrategy(XxlJobExecutorBlockStrategyEnum.SERIAL_EXECUTION.name());
        xxlJobInfo.setGlueType(GlueTypeEnum.BEAN.name());
        xxlJobInfo.setGlueRemark("1");
        xxlJobInfo.setTriggerStatus(1);
        xxlJobInfo.setTriggerNextTime(todayTriggerTime.getTime());
        return xxlJobInfo;
    }

    /**
     * 组合今天的触发时间
     *
     * @param nowDate     今天日期
     * @param triggerTime 触发时间
     * @param zoneId      时区
     * @return {@link Date }
     */
    public Date buildTodayTriggerTime(LocalDate nowDate, LocalTime triggerTime, ZoneId zoneId) {
        LocalDateTime localDateTime = LocalDateTime.of(nowDate, triggerTime);
        ZonedDateTime zonedDateTime = localDateTime.atZone(zoneId);
        return Date.from(zonedDateTime.toInstant());
    }

    /**
     * 统一定时任务创建明天的任务
     */
    public void checkAndCreateXxlJobInfo() {
        // 1、查询所有租户的有效的周期规则
        List<SysScheduleRule> scheduleRules = selectValidScheduleRule();
        if (CollUtil.isEmpty(scheduleRules)) {
            return;
        }
        Date now = new Date();
        Date tomorrow = DateUtil.offsetDay(now, 1);
        log.info("当前时间：{}", now);
        // 2.获取未过期有效的周期规则，并且更新过期无效的规则
        List<SysScheduleRule> invalidScheduleRules = getInvalidScheduleRules(scheduleRules, now);
        // 3.获取明天需要触发的周期规则
        List<SysScheduleRule> validScheduleRules = CollUtil.isEmpty(invalidScheduleRules) ? scheduleRules :
                scheduleRules.stream().filter(x -> !invalidScheduleRules.contains(x)).toList();
        List<SysScheduleRule> executeScheduleRules = batchShouldTriggerToday(validScheduleRules, now);
        if (CollUtil.isNotEmpty(executeScheduleRules)) {
            // 4.组装待执行任务
            Map<Long, XxlJobInfo> xxlJobInfoMap = convertXxlJobInfos(executeScheduleRules, groupId, tomorrow);
            List<XxlJobInfo> xxlJobInfos = new ArrayList<>(xxlJobInfoMap.values());
            // 5.批量插入待执行任务
            xxlJobInfoService.batchInsert(xxlJobInfos);
            // 6.更新最新的jobId
            List<ScheduleJobVo> scheduleJobVos = xxlJobInfoMap.entrySet().stream().map(x -> {
                ScheduleJobVo scheduleJobVo = new ScheduleJobVo();
                scheduleJobVo.setScheduleId(x.getKey());
                scheduleJobVo.setJobId(x.getValue().getId());
                return scheduleJobVo;
            }).toList();
            batchUpdateScheduleLastJobId(scheduleJobVos);
        }
        // 7.删除已执行过的任务
        xxlJobInfoService.batchDeleteByGroupId(groupId);
    }

    public static void main(String[] args) {
//        LocalDateTime triggerTime = LocalDateTime.of(2024, 9, 1, 10, 0, 0);
//        LocalDateTime today = LocalDateTime.of(2024, 9, 7, 11, 0, 0);
//        String timeZoneCode = "UTC+07:00";
////        UTC+8:00
//        ZoneId zoneId = ZoneId.of(timeZoneCode);
//        Date now = new Date();
//        ZonedDateTime zonedDateTime = now.toInstant().atZone(zoneId);
//        ZonedDateTime tomorrowStart = zonedDateTime.truncatedTo(ChronoUnit.DAYS);
//        System.out.println(tomorrowStart);
//        LocalDateTime localDateTime = LocalDateTime.of(2024, 10, 23, 16, 19, 0);
//        System.out.println(Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant()).getTime());
        Date date = new Date(1729771200000L);
        System.out.println(date);
        // 转换回Date类型
//        ZonedDateTime zonedDateTime = newDateTime.atZone(ZoneId.systemDefault());
//        return Date.from(zonedDateTime.toInstant());
//        SysScheduleRule sysScheduleRule = new SysScheduleRule();
//        // 天，每2天
//        sysScheduleRule.setCustomRule("{\"frequency\":1,\"interval\":2}");
        // 月，每月的第8天
//        sysScheduleRule.setCustomRule("{\"frequency\":3,\"interval\":1,\"whichNumber\":8}");
        // 月，每月的第三个星期一、星期四
//        sysScheduleRule.setCustomRule("{\"frequency\":3,\"interval\":1,\"daysOfWeek\":[1,4],\"whichNumber\":3}");
        // 年，每年的9月1日
//        sysScheduleRule.setCustomRule("{\"frequency\":4,\"interval\":1,\"daysOfYear\":\"09-01\"}");
//        boolean result = shouldTriggerToday(sysScheduleRule, triggerTime, today);
//        System.out.println(result);
    }
}




