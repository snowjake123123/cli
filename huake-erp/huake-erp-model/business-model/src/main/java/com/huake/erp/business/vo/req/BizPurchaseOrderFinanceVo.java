package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单相关财务信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单相关财务信息实体类（cu）")
public class BizPurchaseOrderFinanceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3585125636336790431L;

    @ApiModelProperty("付款条件")
    private Integer paymentClause;

    @ApiModelProperty("付款日期(天)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Integer paymentDateDay;

    @ApiModelProperty("付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @ApiModelProperty("账期 天数")
    private Integer paymentDays;

    @ApiModelProperty("自定义条件")
    private String customizeCondition;

    @ApiModelProperty("是否含税 0 否 1 是")
    private Boolean tax;

}
