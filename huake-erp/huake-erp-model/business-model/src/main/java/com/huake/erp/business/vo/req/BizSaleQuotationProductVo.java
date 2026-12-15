package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 销售报价单产品信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价单产品信息实体类（cu）")
public class BizSaleQuotationProductVo implements Serializable {
    private static final long serialVersionUID = -7007814821137881493L;

    /**
     * 产品档案id
     */
    @ApiModelProperty("产品档案id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * 产品缩略图
     */
    @ApiModelProperty("产品缩略图")
    private String productImg;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 产品单价
     */
    @ApiModelProperty("产品单价")
    private String unitPrice;
    /**
     * 报价数量
     */
    @ApiModelProperty("报价数量")
    private Integer pdNum;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private String orderPrice;

}
