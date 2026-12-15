package com.huake.erp.product.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-08-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "产品档案售后记录分页反参实体类")
public class ProductAfterSalesRecordRespVo {

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据状态: 1-未完成 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    @ApiModelProperty(value = "售后类型")
    private String afterSalesType;

    @ApiModelProperty(value = "售后原因")
    private String afterSalesReason;

    @ApiModelProperty(value = "工程师名称集合，多个以','分割")
    private String engineerNames;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "源单类型 12-内销订单 13-出口订单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型")
    private String sourceBillTypeName;
}
