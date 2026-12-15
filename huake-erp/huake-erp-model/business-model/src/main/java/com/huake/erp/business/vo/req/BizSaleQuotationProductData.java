package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 导入销售报价单产品信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-12
 */
@Getter
@Setter
@ToString
public class BizSaleQuotationProductData implements Serializable {
    @Serial
    private static final long serialVersionUID = -1426789071314648459L;

    @ExcelProperty("单据编号")
    private String sheetCode;

    @ExcelIgnore
    private Long quotationId;

    /**
     * 产品档案id
     */
    @ExcelIgnore
    private Long pdId;

    @ExcelProperty("产品编码")
    private String pdCode;

    @ExcelProperty("中文名称")
    private String pdCnName;

    @ExcelProperty("中文型号")
    private String pdCnModel;

    @ExcelProperty("中文规格")
    private String specsCnName;

    @ExcelProperty("单价")
    private String unitPrice;

    @ExcelProperty("订单数量")
    private String pdNum;

    @ExcelProperty("计量单位")
    private String meterUnitName;

    @ExcelProperty("金额")
    private String orderPrice;

    @ExcelProperty("赠品数量")
    private String giveawayCount;

    @ExcelProperty("备注")
    private String remark;

}
