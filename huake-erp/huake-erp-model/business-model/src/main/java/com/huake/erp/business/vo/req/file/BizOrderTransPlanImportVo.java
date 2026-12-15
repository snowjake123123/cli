package com.huake.erp.business.vo.req.file;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 出口订单运输方案导入
 *
 * @author heyangyang
 * @since 2023-10-06
 */
@Getter
@Setter
public class BizOrderTransPlanImportVo implements Serializable {

    /**
     * 单据编号
     */
    @ExcelProperty(index = 0)
    @Size(max = 64, message = "{Size.BizOrderTransPlanImportVo.code}")
    @NotBlank(message = "{NotBlank.BizOrderTransPlanImportVo.code}")
    private String code;

    /**
     * 运输方案(需要转换数据 0 : 物流收货地址 1：客户收货地址 2:退货地址)
     */
    @ExcelProperty(index = 1)
    private String transportationModeName;

    /**
     * 收件单位
     */
    @ExcelProperty(index = 2)
    private String recipient;

    /**
     * 收件人
     */
    @ExcelProperty(index = 3)
    private String addressee;

    /**
     * 收件人电话
     */
    @ExcelProperty(index = 4)
    private String receivingNumber;

    /**
     * 收件人地址
     */
    @ExcelProperty(index = 5)
    private String receivingAddress;

    /**
     * 邮政编码
     */
    @ExcelProperty(index = 6)
    private String postalCode;

    /**
     * 运输方式
     */
    @ExcelProperty(index = 7)
    private String transportName;

    /**
     * 运输单号
     */
    @ExcelProperty(index = 8)
    private String trackingNumber;

    /**
     * 承运商
     */
    @ExcelProperty(index = 9)
    private String carrierName;

    /**
     * 联系人
     */
    @ExcelProperty(index = 10)
    private String contactPerson;

    /**
     * 联系电话
     */
    @ExcelProperty(index = 11)
    private String contactNumber;

    /**
     * 备注
     */
    @ExcelProperty(index = 12)
    private String remark;

}
