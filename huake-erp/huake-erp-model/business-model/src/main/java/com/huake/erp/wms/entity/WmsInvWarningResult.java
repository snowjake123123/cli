package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 库存预警当前结果表
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Getter
@Setter
@ApiModel("库存预警当前结果表")
@TableName("wms_inv_warning_result")
public class WmsInvWarningResult implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("rule_id")
    @ApiModelProperty("库存预警规则id")
    private Long ruleId;

    @TableField("pd_id")
    @ApiModelProperty("ERP产品id")
    private Long pdId;

    @TableField("warehouse_name")
    @ApiModelProperty("本次规则有效仓库名称展示快照")
    private String warehouseName;

    @TableField("inventory_qty")
    @ApiModelProperty("WMS仓内现存库存数量，不含在途且不扣减Reservation")
    private BigDecimal inventoryQty;

    @TableField("max_warning_stock")
    @ApiModelProperty("本次评估使用的最高预警库存")
    private BigDecimal maxWarningStock;

    @TableField("min_warning_stock")
    @ApiModelProperty("本次评估使用的最低预警库存")
    private BigDecimal minWarningStock;

    @TableField("warning_level_type")
    @ApiModelProperty("当前预警类型: 0 未命中 1 普通超量 2 普通不足 3 警告超量 4 警告不足 5 紧急超量 6 紧急不足")
    private Integer warningLevelType;

    @TableField("trigger_status")
    @ApiModelProperty("当前是否命中预警: 0 否 1 是")
    private Integer triggerStatus;

    @TableField("overstock_diff")
    @ApiModelProperty("超量差异，当前库存减最高预警库存")
    private BigDecimal overstockDiff;

    @TableField("shortage_diff")
    @ApiModelProperty("不足差异，最低预警库存减当前库存")
    private BigDecimal shortageDiff;

    @TableField("diff_abs")
    @ApiModelProperty("当前命中方向的差异绝对值")
    private BigDecimal diffAbs;

    @TableField("rule_create_time")
    @ApiModelProperty("规则创建时间排序快照")
    private Date ruleCreateTime;

    @TableField("refreshed_at")
    @ApiModelProperty("最近完整刷新完成时间")
    private Date refreshedAt;

    @TableField("delete_flag")
    @ApiModelProperty("删除标志;0未删除 1已删除")
    private Integer deleteFlag;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户id")
    private Long tenantId;
}
