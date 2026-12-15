package com.huake.erp.ad.vo.req;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 广告消费台账 Excel 导入 DTO
 * <p>
 * 表头（模板：广告月度数据导入模版.xlsx）：
 * 渠道名称*、店铺名称*、年份*、月份*、曝光量、点击量、询盘量、实际消耗
 * <p>
 * 说明行(第1行) + 表头行(第2行) 之后为数据行；后端读取时 headRowIndex=2、dataRowIndex=2。
 *
 * @author 苗朝府
 * @since 2026-08-03
 */
@Getter
@Setter
@ToString
public class AdConsumptionImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "渠道名称", index = 0)
    private String channelName;

    @ExcelProperty(value = "店铺名称", index = 1)
    private String shopName;

    @ExcelProperty(value = "年份", index = 2)
    private Integer statYear;

    /** 月份文本，如 "1月" / "1"，导入时解析为整数 1-12 */
    @ExcelProperty(value = "月份", index = 3)
    private String statMonthText;

    @ExcelProperty(value = "曝光量", index = 4)
    private Long impressions;

    @ExcelProperty(value = "点击量", index = 5)
    private Long clicks;

    @ExcelProperty(value = "询盘量", index = 6)
    private Integer inquiryCount;

    @ExcelProperty(value = "实际消耗", index = 7)
    private BigDecimal actualConsumption;
}
