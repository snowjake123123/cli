package com.huake.erp.business.vo.req.file;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.NumberFormat;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 出口订单费用信息导入
 *
 * @author heyangyang
 * @since 2023-10-06
 */
@Setter
@Getter
public class BizOrderCostImportVo implements Serializable {

    /**
     * 单据编号
     */
    @ExcelProperty(index = 0)
    @Size(max = 64, message = "{Size.BizOrderCostImportVo.code}")
    @NotBlank(message = "{NotBlank.BizOrderCostImportVo.code}")
    private String code;

    /**
     * 费用名称
     */
    @ExcelProperty(index = 1)
    private String costName;

    /**
     * 付费方式
     */
    @ExcelProperty(index = 2)
    private String paymentMethodName;

    /**
     * 收款单位
     */
    @ExcelProperty(index = 3)
    private String collectionUnit;

    /**
     * 金额
     */
    @ExcelProperty(index = 4)
    @NumberFormat("0.00")
    private BigDecimal costAmount;

    /**
     * 备注
     */
    @ExcelProperty(index = 5)
    private String remarks;

}
