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
public class BizDomesticTransPlanImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ExcelIgnore
    private Long orderId;

    @ExcelProperty(value = "单据编号", index = 0)
    private String orderCode;

    @ExcelIgnore
    private Integer transportationModeId;

    @ExcelProperty(value = "方案名称", index = 1)
    private String transportationMode;

    @ExcelProperty(value = "收件单位", index = 2)
    private String recipient;

    @ExcelProperty(value = "收件人", index = 3)
    private String addressee;

    @ExcelProperty(value = "收件人电话", index = 4)
    private String receivingNumber;

    @ExcelProperty(value = "收件地址", index = 5)
    private String receivingAddress;

    @ExcelProperty(value = "邮政编码", index = 6)
    private String postalCode;

    @ExcelIgnore
    private Long transportId;

    @ExcelProperty(value = "运输方式", index = 7)
    private String transportName;

    @ExcelProperty(value = "运输单号", index = 8)
    private String trackingNumber;

    @ExcelIgnore
    private Long carrierId;

    @ExcelProperty(value = "承运商", index = 9)
    private String carrierName;

    @ExcelProperty(value = "联系人", index = 10)
    private String contactPerson;

    @ExcelProperty(value = "联系电话", index = 11)
    private String contactNumber;

    @ExcelProperty(value = "备注", index = 12)
    private String remark;


}
