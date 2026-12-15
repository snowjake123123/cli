package com.huake.erp.common.tools.msg;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.util.List;

/**
 * 节假日接口返回对象
 * <a href="https://date.appworlds.cn/year/2010">...</a>
 *
 * @author gzy
 * @since 2024-08-01
 **/
@Data
@ApiModel("节假日接口返回对象")
public class AppWorldHolidayResult {
    /**
     * 200-服务正常。其他-服务出错
     */
    private Integer code;

    private String msg;

    /**
     * 节假日信息
     */
    private List<AppHolidayData> data;

    @Data
    public static class AppHolidayData {
        /**
         * 日期，格式为`2023-05-01`
         */
        private String date;
        /**
         * 一周中的第几天。值为 1 - 7，分别表示 周一 至 周日
         */
        private int days;
        /**
         * 是否为节假日
         */
        private boolean holiday;
        /**
         * 节假日类型中文名，可能值为 周一 至 周日、假期的名字、某某调休
         */
        private String name;

        public int getType() {
            return holiday ? NumberConstants.TWO : NumberConstants.THREE;
        }

        public boolean isWeekend() {
            return NumberConstants.SIX == days || NumberConstants.SEVEN == days;
        }
    }

    public boolean isSuccess() {
        return NumberConstants.TWO_HUNDRED == code;
    }
}
