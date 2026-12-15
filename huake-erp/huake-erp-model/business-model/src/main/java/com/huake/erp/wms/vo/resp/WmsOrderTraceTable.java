package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author wangkai
 * @since 2023-11-01
 */
@Data
@ApiModel(value = "WmsOrderTraceTable", description = "关联订单-表格数据")
public class WmsOrderTraceTable implements Serializable {

    @Serial
    private static final long serialVersionUID = -8154150391596871868L;

    @ApiModelProperty(value = "订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;

    @ApiModelProperty(value = "单据名称，内销订单/出口订单/采购订单...")
    private String orderName;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "订单状态")
    private Integer billStatus;

    @ApiModelProperty(value = "是否红单")
    private Boolean isRedBill;

    @ApiModelProperty(value = "订单状态名称")
    private String billStatusName;

    @ApiModelProperty(value = "制单人Id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "流转时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date traceTime;
}
