package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 内销订单产品信息导入
 *
 * @author jiangzc
 * @since 2023-09-25
 */
@Getter
@Setter
public class BizDomesticProductImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8537658928352054855L;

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

    @ExcelProperty(value = "单价", index = 5)
    private String unitPrice;

    @ExcelProperty(value = "订单数量", index = 6)
    private String count;

    @ExcelProperty(value = "计量单位", index = 7)
    private String meterUnitName;

    @ExcelProperty(value = "订单金额", index = 8)
    private String orderAmount;

    @ExcelIgnore
    private Integer overShortRatio;

    @ExcelProperty(value = "溢短比例", index = 9)
    private String overShortRatioStr;

    @ExcelIgnore
    private BigDecimal availableStock;

    @ExcelProperty(value = "可用库存", index = 10)
    private String availableStockStr;

    @ExcelIgnore
    private Integer stockUp;

    @ExcelProperty(value = "备货方式", index = 11)
    private String stockUpStr;

    @ExcelProperty(value = "备注", index = 12)
    private String remark;

}
