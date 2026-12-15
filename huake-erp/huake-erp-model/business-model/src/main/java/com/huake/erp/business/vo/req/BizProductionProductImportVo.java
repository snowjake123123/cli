package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 产品档案导入
 *
 * @author jiangzc
 * @since 2023-09-25
 */
@Getter
@Setter
public class BizProductionProductImportVo {

    @ExcelIgnore
    private Long orderId;

    @ExcelProperty(value = "单据编号", index = 0)
    private String orderCode;

    @ExcelIgnore
    private Long pdId;

    @ExcelProperty(value = "产品编码", index = 1)
    private String pdCode;

    @ExcelProperty(value = "中文名称", index = 2)
    private String pdCnName;

    @ExcelIgnore
    private String pdEnName;

    @ExcelProperty(value = "中文型号", index = 3)
    private String pdCnModel;

    @ExcelIgnore
    private String pdEnModel;

    @ExcelProperty(value = "中文规格", index = 4)
    private String specsCnName;

    @ExcelIgnore
    private String specsEnName;

    @ExcelProperty(value = "生产数量", index = 5)
    private String productionNum;

    @ExcelProperty(value = "计量单位", index = 6)
    private String meterUnitName;

    @ExcelProperty(value = "成本单价", index = 7)
    private String unitPrice;

    @ExcelProperty(value = "成本金额", index = 8)
    private String orderAmount;

    @ExcelProperty(value = "生产周期", index = 9)
    private String productionCycle;

    @ExcelProperty(value = "备注", index = 10)
    private String remark;
}
