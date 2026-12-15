package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 售后服务单-列表数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "BizAfterSalesOrderListResp", description = "售后服务单-列表数据")
public class BizAfterSalesOrderListResp implements Serializable {
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态: 1-未完成 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "售后工程师名称")
    private String engineerNames;

    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单类型 12-内销订单 13-出口订单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private Integer flowState;

    @ApiModelProperty(value = "发货状态: 0 空 1 未生成 2 未发货 3 部分发货 4 已发货")
    private Integer shippingStatus;

    @ApiModelProperty(value = "退货状态: 0 空 1 未生成 2 未入库 3 部分入库 4 已入库")
    private Integer returnStatus;

    @ApiModelProperty(value = "退款状态: 0 空 1 未生成 2 未付款 4 已付款 ")
    private Integer refundStatus;
}

