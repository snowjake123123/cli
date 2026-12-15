package com.huake.erp.business.vo.resp.supply;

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
 * 供货计划单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Getter
@Setter
@ToString
@ApiModel("供货计划单列表响应实体类")
public class BizSupplyPlanPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2165750716613924944L;

    @ApiModelProperty("供货计划单id")
    private Long id;

    @ApiModelProperty("单据编号")
    private String code;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("单据状态")
    private Integer status;

    @ApiModelProperty("销售类型")
    private Integer saleType;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源制单人姓名")
    private String sourceOrderByName;

    @ApiModelProperty("销售订单编号")
    private String saleOrderCode;

    private Integer saleOrderType;

    @ApiModelProperty("销售订单制单人姓名")
    private String saleOrderByName;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("订单作废状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("询价人ID")
    private Long preparedBy;

    @ApiModelProperty("询价人姓名")
    private String preparedName;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("协作人姓名")
    private String cooperationName;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员")
    private String followerName;

    @ApiModelProperty("销售询价单主键id")
    private Long saleInquiryId;

    @ApiModelProperty("销售询价单号")
    private String saleSheetCode;

    @ApiModelProperty("采购询价单主键id")
    private Long purInquiryId;

    @ApiModelProperty("采购询价单编号")
    private String purSheetCode;
}
