package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 产品档案导入
 *
 * @author jiangzc
 * @since 2023-09-25
 */
@Getter
@Setter
public class BizProductionBaseImportVo implements Serializable {

    @ExcelIgnore
    private Long orderId;

    @ExcelProperty(value = "单据编码", index = 0)
    private String orderCode;

    @ExcelIgnore
    private Date orderTime;

    @ExcelProperty(value = "单据日期", index = 1)
    private String orderTimeStr;

    @ExcelIgnore
    private Integer sourceOrderType;

    @ExcelProperty(value = "源单类型", index = 2)
    private String sourceOrderTypeName;

    @ExcelIgnore
    private Long sourceOrderId;

    @ExcelProperty(value = "源单编号", index = 3)
    private String sourceOrderCode;

    @ExcelIgnore
    private Long sourcePreparedBy;

    @ExcelProperty(value = "源制单人", index = 4)
    private String sourcePreparedName;

    @ExcelIgnore
    private Long customerId;

    @ExcelProperty(value = "客户编码", index = 5)
    private String customerCode;

    @ExcelProperty(value = "生产单位", index = 6)
    private String deptCode;

    @ExcelIgnore
    private String deptName;

    @ExcelIgnore
    private Date deliveryDate;

    @ExcelProperty(value = "预计交货日期", index = 7)
    private String estimatedDeliveryDate;

    @ExcelIgnore
    private Long createBy;

    @ExcelIgnore
    private String createName;

    @ExcelProperty(value = "制单人", index = 8)
    private String createUserCode;

    @ExcelProperty(value = "订单备注", index = 9)
    private String remark;
}
