package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 周期组件错误码（46000 ~ 46999）
 * 通用错误码名称以 FMS 开头,各单据以单据名称开头,不同单词以下划线分隔
 * 尽量见名知意,不要在乎长短,避免含糊不清
 * 能用通用错误码尽量避免重复创建意思相近的错误信息
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/schedule.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/schedule_en.properties
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-27
 */
public interface ScheduleErrorCode extends BaseErrorCode {

    ErrorCodeModel SCHEDULE_CUSTOM_RULE_END_TYPE_NULL = new ErrorCodeModel(46000, "自定义周期规则结束重复类型不能为空!");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_LIMIT_COUNT_NULL = new ErrorCodeModel(46001, "自定义周期规则限制次数不能为空!");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_END_TIME_NULL = new ErrorCodeModel(46002, "自定义周期规则重复结束时间不能为空!");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_NULL = new ErrorCodeModel(46003, "自定义周期规则不能为空!");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_INTERVAL_NULL = new ErrorCodeModel(46004, "自定义周期规则重复间隔不能为空");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_FREQUENCY_NULL = new ErrorCodeModel(46005, "自定义周期规则重复频率不能为空");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_WEEK_NULL = new ErrorCodeModel(46006, "自定义周期规则星期不能为空");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_MONTH_NULL = new ErrorCodeModel(46007, "自定义周期规则月设置不完整");
    ErrorCodeModel SCHEDULE_TRIGGER_TIME_NULL = new ErrorCodeModel(46008, "周期规则触发时间不能为空");
    ErrorCodeModel SCHEDULE_TYPE_NULL = new ErrorCodeModel(46009, "周期规则周期重复类型不能为空");
    ErrorCodeModel SCHEDULE_CUSTOM_RULE_YEAR_NULL = new ErrorCodeModel(46010, "自定义周期规则年设置不完整");

    /**
     * 空方法
     */
    @Override
    void empty();
}
