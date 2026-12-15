package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 库存盘点单盘点人关联信息表;
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ApiModel("库存盘点单盘点人关联信息表")
@TableName("wms_inventory_checker_relation")
public class WmsInventoryCheckerRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = 1236672862088340177L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("plan_id")
    @ApiModelProperty("计划单id")
    private Long planId;

    @TableField("checker_id")
    @ApiModelProperty("盘点人id(userId)")
    @NotNull(message = "{NotNull.WmsInventoryCheckerRelation.checkerId}")
    private Long checkerId;

    @TableField("checker_name")
    @NotNull(message = "{NotNull.WmsInventoryCheckerRelation.checkerName}")
    @ApiModelProperty("盘点人姓名")
    private String checkerName;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
