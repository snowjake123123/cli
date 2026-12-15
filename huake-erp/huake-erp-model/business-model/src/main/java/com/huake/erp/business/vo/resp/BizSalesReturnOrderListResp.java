package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 销售退货单-列表数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "BizSalesReturnOrderListResp", description = "销售退货单-列表数据")
public class BizSalesReturnOrderListResp implements Serializable {
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期", notes = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态: 1-未完成 2-执行中 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "制单人名称")
    private String createName;
    private Long createBy;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单类型 12-内销订单 13-出口订单 40-售后服务单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "审核状态 0-待审核 1-审核通过 2-审核驳回 4-未提交")
    private Integer flowState;

    @ApiModelProperty(value = "入库状态 0-未入库 1-部分入库 2-已入库")
    private Integer entryStatus;

    @ApiModelProperty(value = "是否赠品订单")
    private Boolean isGiveaway;
}

