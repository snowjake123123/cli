package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateSendReqVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Objects;
import java.util.Set;

/**
 * 考勤确认相对发送日的时间设置与执行时间计算。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
public class HrAttConfirmTimeService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Set<Integer> DAY_OPTIONS = Set.of(1, 2, 3, 4, 5, 6, 7, 10, 15, 30);

    /**
     * 关闭的选项清空配置；开启时按相对天数、当天时刻及提前提醒小时数校验。
     */
    public void validateAndNormalize(HrAttConfirmCreateSendReqVo request) {
        if (!isSwitch(request.getSignatureFlag()) || !isSwitch(request.getAutoConfirmFlag())
                || !isSwitch(request.getScheduleFlag())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        if (Objects.equals(request.getAutoConfirmFlag(), 0)) {
            request.setAutoConfirmDays(null);
            request.setAutoConfirmTime(null);
        } else if (!isRelativeTime(request.getAutoConfirmDays(), request.getAutoConfirmTime())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_AUTO_TIME_INVALID);
        }
        if (Objects.equals(request.getScheduleFlag(), 0)) {
            request.setScheduleDays(null);
            request.setScheduleTimeOfDay(null);
            request.setScheduleRemindHours(null);
        } else {
            if (!isRelativeTime(request.getScheduleDays(), request.getScheduleTimeOfDay())) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SCHEDULE_TIME_INVALID);
            }
            requireRemindHours(request.getScheduleRemindHours());
        }
    }

    /**
     * 持久化确认单前预检时间先后关系，避免错误设置创建出不可发送的确认单。
     */
    public void validateBeforeCreate(HrAttConfirmCreateSendReqVo request) {
        HrAttConfirmEmployee settings = new HrAttConfirmEmployee();
        BeanUtils.copyProperties(request, settings);
        resolveForSend(settings, new Date());
    }

    /**
     * 幂等提交比较原始设置，避免将发送后计算出的绝对时间与相对时间配置混比。
     */
    public boolean sameSettings(HrAttConfirmEmployee employee, HrAttConfirmCreateSendReqVo request) {
        return Objects.equals(employee.getSignatureFlag(), request.getSignatureFlag())
                && Objects.equals(employee.getAutoConfirmFlag(), request.getAutoConfirmFlag())
                && (Objects.equals(request.getAutoConfirmFlag(), 0)
                || (Objects.equals(employee.getAutoConfirmDays(), request.getAutoConfirmDays())
                && Objects.equals(employee.getAutoConfirmTime(), request.getAutoConfirmTime())))
                && Objects.equals(employee.getScheduleFlag(), request.getScheduleFlag())
                && (Objects.equals(request.getScheduleFlag(), 0)
                || (Objects.equals(employee.getScheduleDays(), request.getScheduleDays())
                && Objects.equals(employee.getScheduleTimeOfDay(), request.getScheduleTimeOfDay())
                && Objects.equals(employee.getScheduleRemindHours(), request.getScheduleRemindHours())));
    }

    /**
     * 首次发送、失败重试及撤回重发均基于本次实际发送日计算；联动补偿复用已保存时间。
     */
    public void resolveForSend(HrAttConfirmEmployee employee, Date sendTime) {
        Date automaticTime = null;
        if (Objects.equals(employee.getAutoConfirmFlag(), 1)) {
            if (!isRelativeTime(employee.getAutoConfirmDays(), employee.getAutoConfirmTime())) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_AUTO_TIME_INVALID);
            }
            automaticTime = relativeTime(sendTime, employee.getAutoConfirmDays(), employee.getAutoConfirmTime());
        }
        Date calendarTime = null;
        if (Objects.equals(employee.getScheduleFlag(), 1)) {
            if (!isRelativeTime(employee.getScheduleDays(), employee.getScheduleTimeOfDay())) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SCHEDULE_TIME_INVALID);
            }
            requireRemindHours(employee.getScheduleRemindHours());
            calendarTime = relativeTime(sendTime, employee.getScheduleDays(), employee.getScheduleTimeOfDay());
            if (automaticTime != null && calendarTime.after(automaticTime)) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_TIME_ORDER_INVALID);
            }
        }
        employee.setSendTime(sendTime);
        employee.setPlanAutoConfirmTime(automaticTime);
        employee.setScheduleTime(calendarTime);
    }

    /**
     * 以创建时保存的提前提醒小时数计算本次发送版本的提醒时间。
     */
    public Date scheduleRemindTime(HrAttConfirmEmployee employee) {
        return Objects.equals(employee.getScheduleFlag(), 1) && employee.getScheduleTime() != null
                ? new Date(employee.getScheduleTime().getTime() - scheduleRemindMinutes(employee) * 60_000L) : null;
    }

    /**
     * 日程服务使用分钟，换算前校验必填、正数与整数范围，避免溢出后错误提醒。
     */
    public int scheduleRemindMinutes(HrAttConfirmEmployee employee) {
        requireRemindHours(employee.getScheduleRemindHours());
        return employee.getScheduleRemindHours() * 60;
    }

    /**
     * 开启日程时要求有效的提前小时数，确保换算后符合日程服务的整数分钟范围。
     */
    private void requireRemindHours(Integer hours) {
        if (hours == null || hours < 1 || hours > Integer.MAX_VALUE / 60) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REMIND_TIME_INVALID);
        }
    }

    private boolean isSwitch(Integer flag) {
        return Objects.equals(flag, 0) || Objects.equals(flag, 1);
    }

    private boolean isRelativeTime(Integer days, String time) {
        return days != null && DAY_OPTIONS.contains(days) && time != null
                && time.matches("^([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$");
    }

    private Date relativeTime(Date sendTime, int days, String time) {
        // “发送后第N天”以北京时间发送日期加N天计算，不按N个24小时累加。
        return Date.from(sendTime.toInstant().atZone(BUSINESS_ZONE).toLocalDate()
                .plusDays(days).atTime(LocalTime.parse(time)).atZone(BUSINESS_ZONE).toInstant());
    }

}
