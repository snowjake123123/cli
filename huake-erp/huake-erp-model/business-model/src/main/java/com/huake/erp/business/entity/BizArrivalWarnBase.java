package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("入库通知单基础信息表")
@TableName("biz_arrival_warn_base")
public class BizArrivalWarnBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 4690051826907486710L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("bill_code")
    @ApiModelProperty("单据编号")
    private String billCode;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @TableField("storage_date")
    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date storageDate;

    @TableField("warehouse_id")
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @TableField("warehouse_name")
    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @TableField("sales_order_id")
    @ApiModelProperty("销售订单id")
    private Long salesOrderId;

    @TableField("sales_order_code")
    @ApiModelProperty("销售订单编号")
    private String salesOrderCode;

    @TableField("sales_order_type")
    @ApiModelProperty("销售订单类型")
    private Integer salesOrderType;

    @TableField("sales_order_by")
    @ApiModelProperty("销售订单制单人id")
    private Long salesOrderBy;

    @TableField("sales_order_by_name")
    @ApiModelProperty("销售订单制单人姓名")
    private String salesOrderByName;

    @TableField("purchase_order_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseOrderId;

    @TableField("purchase_order_code")
    @ApiModelProperty("采购订单编号")
    private String purchaseOrderCode;

    @TableField("purchase_order_by")
    @ApiModelProperty("采购订单制单人id")
    private Long purchaseOrderBy;

    @TableField("purchase_order_by_name")
    @ApiModelProperty("采购订单制单人姓名")
    private String purchaseOrderByName;

    @TableField("entry_order_id")
    @ApiModelProperty("入库单id")
    private Long entryOrderId;

    @TableField("entry_order_code")
    @ApiModelProperty("入库单编号")
    private String entryOrderCode;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @TableField("bill_status")
    @ApiModelProperty("单据状态 5已作废 其他未作废")
    private String billStatus;
}