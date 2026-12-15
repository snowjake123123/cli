package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 电商订单高级查询条件
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizEcommerceOrderPageAdvancedReqVo", description = "电商订单高级查询条件")
public class BizEcommerceOrderPageAdvancedReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户国家")
    private String customerCountryName;

    @ApiModelProperty("客户城市")
    private String customerCity;

    //联系人
    @ApiModelProperty("联系人")
    private String customerUser;

    @ApiModelProperty("销售部门")
    private String saleDepartment;

    @ApiModelProperty("制单人id")
    private Long preparedId;

    @ApiModelProperty("销售部门id")
    private Long deptId;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品型号")
    private String pdCnModel;
}
