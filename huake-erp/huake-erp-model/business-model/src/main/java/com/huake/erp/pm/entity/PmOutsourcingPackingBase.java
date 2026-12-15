package com.huake.erp.pm.entity;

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

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("pm_outsourcing_packing_base")
@ApiModel(value = "PmOutsourcePackingBase", description = "委外拣配单")
public class PmOutsourcingPackingBase extends BaseModel {

    @ApiModelProperty(value = "主键")
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    private Long orderId;

    @ApiModelProperty(value = "单据编号")
    @TableField("bill_code")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField("bill_date")
    private Date billDate;

    @ApiModelProperty(value = "单据状态")
    @TableField("bill_status")
    private Integer billStatus;

    @ApiModelProperty(value = "审核流程ID")
    @TableField("instance_id")
    private Long instanceId;

    @ApiModelProperty(value = "审核状态")
    @TableField("flow_status")
    private Integer flowStatus;

    @ApiModelProperty(value = "冻结状态")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "检验状态: WmsCheckStatusEnum")
    @TableField("check_status")
    private Integer checkStatus;

    @ApiModelProperty(value = "源单ID")
    @TableField("source_order_id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号")
    @TableField("source_order_code")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源单类型")
    @TableField("source_order_type")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "源制单人ID")
    @TableField("source_order_prepared_by")
    private Long sourceOrderPreparedBy;

    @ApiModelProperty(value = "源制单人")
    @TableField("source_order_prepared_name")
    private String sourceOrderPreparedName;

    @ApiModelProperty(value = "委外订单id")
    private Long outsourceOrderId;

    @ApiModelProperty(value = "委外订单号")
    private String outsourceOrderCode;

    @ApiModelProperty(value = "承运商id")
    private Long carrierId;

    @ApiModelProperty(value = "承运商名称")
    private String carrierName;

    @ApiModelProperty(value = "销售订单类型")
    @TableField("sale_type")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单ID")
    @TableField("sale_id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    @TableField("sale_code")
    private String saleCode;

    @ApiModelProperty(value = "销售订单制单人ID")
    @TableField("sale_create_by")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售源制单人名称")
    @TableField("sale_create_name")
    private String saleCreateName;

    @ApiModelProperty(value = "制单人")
    @TableField("prepared_by")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    @TableField("prepared_name")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    @TableField("cooperation_by")
    private Long cooperationBy;

    @ApiModelProperty(value = "协作人")
    @TableField(exist = false)
    private String cooperationName;

    @ApiModelProperty(value = "来源")
    @TableField("source")
    private Integer source;

    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;

    @ApiModelProperty(value = "组织ID")
    @TableField("org_id")
    private Long orgId;


}
