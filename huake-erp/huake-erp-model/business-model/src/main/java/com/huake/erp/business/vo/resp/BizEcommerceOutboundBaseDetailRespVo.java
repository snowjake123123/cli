package com.huake.erp.business.vo.resp;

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
 * 电商出库单基础信息详情返回对象
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单基础信息详情返回对象")
public class BizEcommerceOutboundBaseDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("联系人")
    private String customerUser;

    @ApiModelProperty("联系电话")
    private String customerNumber;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源单制单人")
    private Long sourcePreparedBy;

    @ApiModelProperty("源单制单人名称")
    private String sourcePreparedName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("收款状态")
    private Integer receiptStatus;

    @ApiModelProperty("备注")
    private String remark;
}
