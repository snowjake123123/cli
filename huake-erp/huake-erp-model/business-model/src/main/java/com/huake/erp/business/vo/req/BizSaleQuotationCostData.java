package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 导入销售报价单费用信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-19
 */
@Getter
@Setter
@ToString
public class BizSaleQuotationCostData implements Serializable {
    @Serial
    private static final long serialVersionUID = -5859328874822583742L;

    @ExcelIgnore
    private Long quotationId;

    @ExcelProperty("单据编号")
    private String sheetCode;

    @ExcelIgnore
    private Long expenseId;

    @ExcelProperty("费用名称")
    private String expenseName;

    /**
     * 付费方式id
     */
    @ExcelIgnore
    private Long paymentId;

    @ExcelProperty("付费方式名称")
    private String paymentName;

    @ExcelProperty("收款单位")
    private String payee;

    @ExcelProperty("金额")
    private String amount;

    @ApiModelProperty("备注")
    private String remark;


}
