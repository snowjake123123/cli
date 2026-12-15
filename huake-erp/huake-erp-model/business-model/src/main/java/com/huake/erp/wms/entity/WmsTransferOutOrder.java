package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 库存调拨出库单(WmsTransferOutOrder)实体类
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_transfer_out_order")
@ApiModel(value = "WmsTransferOutOrder", description = "库存调拨出库单")
public class WmsTransferOutOrder extends BaseModel {

    @Serial
    private static final long serialVersionUID = -58039557535659912L;


    @ApiModelProperty("库存调拨出库单id")
    @TableId
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("调拨状态 1未完成 3已完成")
    private Integer orderStatus;

    @ApiModelProperty("调出仓库id")
    @NotNull(message = "{NotNull.WmsTransferOutOrder.outWarehouseId}")
    private Long outWarehouseId;

    @ApiModelProperty("调出仓库名称")
    @NotBlank(message = "{NotBlank.WmsTransferOutOrder.outWarehouseName}")
    private String outWarehouseName;

    @ApiModelProperty("调入仓库id")
    @NotNull(message = "{NotNull.WmsTransferOutOrder.inWarehouseId}")
    private Long inWarehouseId;

    @ApiModelProperty("调入仓库名称")
    @NotBlank(message = "{NotBlank.WmsTransferOutOrder.inWarehouseName}")
    private String inWarehouseName;

    @ApiModelProperty("备注信息")
    private String orderRemarks;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;


}

