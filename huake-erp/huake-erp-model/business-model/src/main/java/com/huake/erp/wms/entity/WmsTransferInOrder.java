package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 库存调拨入库单(WmsTransferInOrder)实体类
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_transfer_in_order")
@ApiModel(value = "WmsTransferInOrder", description = "库存调拨入库单")
public class WmsTransferInOrder extends BaseModel {

    @Serial
    private static final long serialVersionUID = 766254202850882630L;


    /**
     * 库存调拨入库单主键
     */
    @ApiModelProperty("库存调拨出库单id")
    @TableId
    private Long orderId;

    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;

    /**
     * 来源调拨出库单 ID
     */
    @ApiModelProperty("库存调拨出库单id")
    private Long sourceOrderId;

    /**
     * 单据日期，格式 yyyy-MM-dd
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    /**
     * 调拨状态：1 未完成 3 已完成
     */
    @ApiModelProperty("调拨状态 1未完成 3已完成")
    private Integer orderStatus;

    /**
     * 备注信息
     */
    @ApiModelProperty("备注信息")
    private String orderRemarks;

    /**
     * 审核流程实例 ID
     */
    @ApiModelProperty("审核流程id")
    private Long instanceId;

    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;

    /**
     * 所属组织 ID
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

    /**
     * 审核状态（联查回显，不落库）
     */
    @ApiModelProperty("审核状态")
    @TableField(exist = false)
    private Integer approvalStatus;

    /**
     * 调出仓库 ID（联查回显，不落库）
     */
    @ApiModelProperty("调出仓库id")
    @TableField(exist = false)
    private Long outWarehouseId;

    /**
     * 调出仓库名称（联查回显，不落库）
     */
    @ApiModelProperty("调出仓库名称")
    @TableField(exist = false)
    private String outWarehouseName;

    /**
     * 调入仓库 ID（联查回显，不落库）
     */
    @ApiModelProperty("调入仓库id")
    @TableField(exist = false)
    private Long inWarehouseId;

    /**
     * 调入仓库名称（联查回显，不落库）
     */
    @ApiModelProperty("调入仓库名称")
    @TableField(exist = false)
    private String inWarehouseName;

    /**
     * 调入仓库是否启用仓位管理：0 启用 1 禁用（回显自 sys_warehouse，不落库）
     */
    @ApiModelProperty("调入仓库是否启用仓位管理：0 启用 1 禁用（回显自 sys_warehouse）")
    @TableField(exist = false)
    private Integer positionManagement;

}

