package com.huake.erp.crm.enums;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.crm.vo.req.CustomerPeriodFilterVo;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Date;

/**
 * 高级搜索时间范围选项（联系时间/日程日期/指导建议共用）
 * 0 不限 1 近7天 2 近30天 3 本月 4 上月 5 近90天 6 自定义
 *
 * @author heyangyang
 * @since 2026-09-16
 */
@Getter
@AllArgsConstructor
public enum CustomerFilterRangeTypeEnum {

    UNLIMITED(0, "不限"),
    LAST_SEVEN_DAYS(1, "近7天"),
    LAST_THIRTY_DAYS(2, "近30天"),
    THIS_MONTH(3, "本月"),
    LAST_MONTH(4, "上月"),
    LAST_NINETY_DAYS(5, "近90天"),
    CUSTOM(6, "自定义");

    private final Integer key;

    private final String desc;

    /**
     * 根据key获取枚举，未匹配返回null
     *
     * @param key rangeType
     * @return 枚举
     */
    public static CustomerFilterRangeTypeEnum of(Integer key) {
        if (key == null) {
            return null;
        }
        for (CustomerFilterRangeTypeEnum item : values()) {
            if (item.getKey().equals(key)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 把时间范围选项换算为具体的起止时间（半开区间 [startDate, endDate)）并回填到筛选条件中，
     * 相对周期按自然日计算且包含当天（近7天 = 今天往前推6个自然日的0点 ~ 明天0点），
     * 自定义为起止日期闭区间（结束边界取结束日期次日0点），换算后 startDate/endDate 即最终查询条件。
     * 不限、未传、自定义缺少任一起止日期、非法值 → 清空起止日期（表示不加该筛选条件）。
     * 同一请求内多处入口（列表/漏斗/ES构建器兜底）可重复调用：换算完成标记后置，仅首次生效。
     *
     * @param filter 时间范围筛选条件
     */
    public static void resolvePeriod(CustomerPeriodFilterVo filter) {
        if (filter == null || filter.isResolved()) {
            return;
        }
        filter.setResolved(true);
        CustomerFilterRangeTypeEnum rangeType = of(filter.getRangeType());
        if (rangeType == null || rangeType == UNLIMITED) {
            clearPeriod(filter);
            return;
        }
        Date now = new Date();
        switch (rangeType) {
            case LAST_SEVEN_DAYS -> fillPeriod(filter, DateUtil.beginOfDay(DateUtil.offsetDay(now, -6)),
                    DateUtil.beginOfDay(DateUtil.offsetDay(now, 1)));
            case LAST_THIRTY_DAYS -> fillPeriod(filter, DateUtil.beginOfDay(DateUtil.offsetDay(now, -29)),
                    DateUtil.beginOfDay(DateUtil.offsetDay(now, 1)));
            case LAST_NINETY_DAYS -> fillPeriod(filter, DateUtil.beginOfDay(DateUtil.offsetDay(now, -89)),
                    DateUtil.beginOfDay(DateUtil.offsetDay(now, 1)));
            case THIS_MONTH -> fillPeriod(filter, DateUtil.beginOfMonth(now),
                    DateUtil.beginOfMonth(DateUtil.offsetMonth(now, 1)));
            case LAST_MONTH -> fillPeriod(filter, DateUtil.beginOfMonth(DateUtil.offsetMonth(now, -1)),
                    DateUtil.beginOfMonth(now));
            case CUSTOM -> {
                if (filter.getStartDate() == null || filter.getEndDate() == null) {
                    clearPeriod(filter);
                } else {
                    fillPeriod(filter, DateUtil.beginOfDay(filter.getStartDate()),
                            DateUtil.beginOfDay(DateUtil.offsetDay(filter.getEndDate(), 1)));
                }
            }
            default -> clearPeriod(filter);
        }
    }

    private static void fillPeriod(CustomerPeriodFilterVo filter, Date startDate, Date endDate) {
        filter.setStartDate(startDate instanceof java.util.Date ? new Date(startDate.getTime()) : startDate);
        filter.setEndDate(endDate instanceof java.util.Date ? new Date(endDate.getTime()) : endDate);
    }

    private static void clearPeriod(CustomerPeriodFilterVo filter) {
        filter.setStartDate(null);
        filter.setEndDate(null);
    }
}
