package com.huake.erp.common.tools.msg;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.util.Map;

/**
 * 节假日接口返回对象
 * <a href="https://timor.tech/api/holiday/year/2024?type=Y&week=N">...</a>
 *
 * @author zhangfan
 * @since 2024-04-01
 **/
@Data
@ApiModel("节假日接口返回对象")
public class DateHolidayResult {

    /**
     * 0服务正常。-1服务出错
     */
    private Integer code;

    /**
     * 节假日信息
     */
    private Map<String, Holiday> holiday;

    /**
     * 节假日类型 只有明确指定参数 type=Y 时才返回类型信息
     */
    private Map<String, HolidayType> type;

    @Data
    public static class Holiday {
        /**
         * true: 表示是节假日 false: 表示为调休
         */
        private boolean holiday;
        /**
         * 节假日的中文名
         */
        private String name;
        /**
         * 薪资倍数，3表示是3倍工资
         */
        private Integer wage;
        /**
         * 节假日的日期
         */
        private String date;
    }

    @Data
    public static class HolidayType {
        /**
         * 节假日类型，分别表示 工作日、周末、节日、调休。
         * enum(0, 1, 2, 3)
         */
        private int type;
        /**
         * 节假日类型中文名，可能值为 周一 至 周日、假期的名字、某某调休
         */
        private String name;
        /**
         * 一周中的第几天。值为 1 - 7，分别表示 周一 至 周日
         */
        private int week;

        public boolean isWeekend() {
            return NumberConstants.SIX == week || NumberConstants.SEVEN == week;
        }
    }

    public boolean isSuccess() {
        return NumberConstants.ZERO == code;
    }

}
