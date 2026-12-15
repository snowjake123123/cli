package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 库存盘点计划信息表;
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ApiModel("库存盘点计划信息表")
@TableName("wms_inventory_check_plan")
public class WmsInventoryCheckPlanBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 3120040778609831248L;
    /**
     * 计划单id
     */
    @TableId(value = "plan_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划单id")
    private Long planId;
    /**
     * 单据编号
     */
    @TableField("plan_code")
    @ApiModelProperty("单据编号")
    private String planCode;
    /**
     * 盘点日期
     */
    @TableField("stock_date")
    @ApiModelProperty("盘点日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date stockDate;
    /**
     * 计划名称
     */
    @TableField("plan_name")
    @ApiModelProperty("计划名称")
    private String planName;
    /**
     * 计划单状态; 1:未生成，2：已生成
     */
    @TableField("plan_state")
    @ApiModelProperty("计划单状态; 1:未生成，2：已生成")
    private Integer planState;
    /**
     * 仓库主管id
     */
    @TableField("warehouse_leader")
    @ApiModelProperty("仓库主管id")
    private Long warehouseLeader;
    /**
     * 仓库主管姓名
     */
    @TableField("warehouse_leader_name")
    @ApiModelProperty("仓库主管姓名")
    private String warehouseLeaderName;
    /**
     * 盘点方式;1：全盘，2：按商品盘点
     */
    @TableField("inventory_type")
    @ApiModelProperty("盘点方式;1：全盘，2：按商品盘点")
    private Integer inventoryType;
    /**
     * 仓库id
     */
    @TableField("warehouse_id")
    @ApiModelProperty("仓库id")
    private Long warehouseId;
    /**
     * 仓库名称
     */
    @TableField("warehouse_name")
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 盘点说明
     */
    @TableField("remark")
    @ApiModelProperty("盘点说明")
    private String remark;
    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 创建人姓名
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
