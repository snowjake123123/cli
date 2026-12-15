package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 采购/生产退货单-列表数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "BizSupplyReturnListResp", description = "退货单-列表数据")
public class BizSupplyReturnListResp implements Serializable {

    @Serial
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

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "退货联系人名称")
    private String contactName;

    @ApiModelProperty(value = "部门名称")
    private String deptName;

    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单类型 3-采购订单 7-生产任务单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "出库状态 1-未出库 3-已出库")
    private Integer outboundStatus;
}

