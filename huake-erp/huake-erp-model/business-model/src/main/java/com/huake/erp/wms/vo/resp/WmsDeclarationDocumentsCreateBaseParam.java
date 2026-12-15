package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-07-17
 */
@Getter
@Setter
public class WmsDeclarationDocumentsCreateBaseParam implements Serializable {

    @ApiModelProperty("销售订单ID")
    private String saleIds;

    @ApiModelProperty(value = "销售单号")
    @TableField("sale_no")
    private String saleNo;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty(value = "客户地址")
    private String customerAddress;

    @ApiModelProperty(value = "客户所在国家id")
    private Long customerCountryId;

    @ApiModelProperty(value = "客户所在国家")
    private String customerCountryName;

    @ApiModelProperty(value = "联系人")
    private String contactName;

    @ApiModelProperty(value = "联系人电话")
    private String contactPhone;

    @ApiModelProperty(value = "币别id")
    private Long currencyId;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "币别符号")
    private String currencySymbol;

    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "选中的销售订单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty(value = "选中的销售订单类型")
    private Integer selectedSaleType;

    @ApiModelProperty(value = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;
}
