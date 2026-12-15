package com.huake.erp.pm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-08-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "委外拣配单分页查询返回DTO")
public class PmOutsourcePackingPageVo {

    @ApiModelProperty(value = "单据id")
    private Long orderId;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据状态")
    private Integer billStatus;

    @ApiModelProperty(value = "审核状态")
    private Integer flowStatus;

    @ApiModelProperty(value = "冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "制单人")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    private Long cooperationBy;

    @ApiModelProperty(value = "协作人")
    private String cooperationName;

    @ApiModelProperty(value = "销售单号")
    private String saleCode;

    @ApiModelProperty(value = "委外订单号")
    private String outsourceOrderCode;

    @ApiModelProperty(value = "委外发料单号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "发料单制单人")
    private String sourceOrderPreparedName;

    @ApiModelProperty(value = "承运商名称")
    private String carrierName;

    @ApiModelProperty(value = "检验状态")
    private Integer checkStatus;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "备注")
    private String remark;
}
