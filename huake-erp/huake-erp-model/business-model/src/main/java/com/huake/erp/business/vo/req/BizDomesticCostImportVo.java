package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 内销订单产品信息导入
 *
 * @author jiangzc
 * @since 2023-10-12
 */
@Getter
@Setter
public class BizDomesticCostImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ExcelIgnore
    private Long orderId;

    @ExcelProperty(value = "单据编号", index = 0)
    private String orderCode;

    @ExcelIgnore
    private Long costId;

    @ExcelProperty(value = "费用名称", index = 1)
    private String costName;

    @ExcelIgnore
    private Long paymentMethodId;

    @ExcelProperty(value = "付费方式", index = 2)
    private String paymentMethodName;

    @ExcelProperty(value = "收款单位", index = 3)
    private String collectionUnit;

    @ExcelProperty(value = "金额", index = 4)
    private String costAmount;

    @ExcelProperty(value = "备注", index = 5)
    private String remark;

}
