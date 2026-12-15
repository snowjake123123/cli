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
 * 库存盘点单基础信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ApiModel("库存盘点单基础信息表")
@TableName("wms_inventory_check_base")
public class WmsInventoryCheckBillBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 7073490431807781258L;

    @TableId(value = "check_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("盘点单id")
    private Long checkId;

    @TableField("instance_id")
    @ApiModelProperty("流程id")
    private Long instanceId;

    @TableField("check_code")
    @ApiModelProperty("盘点单编号")
    private String checkCode;

    @TableField("plan_name")
    @ApiModelProperty("计划名称")
    private String planName;

    @TableField("stock_date")
    @ApiModelProperty("盘点日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date stockDate;

    @TableField("check_state")
    @ApiModelProperty("计划单状态")
    private Integer checkState;

    @TableField("warehouse_leader")
    @ApiModelProperty("仓库主管id")
    private Long warehouseLeader;

    @TableField("warehouse_leader_name")
    @ApiModelProperty("仓库主管姓名")
    private String warehouseLeaderName;
    /**
     * 盘点方式;1：全盘，2：按商品盘点
     */
    @TableField("inventory_type")
    @ApiModelProperty("盘点方式")
    private Integer inventoryType;

    @TableField("warehouse_id")
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @TableField("warehouse_name")
    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @TableField("source_order_id")
    @ApiModelProperty("来源单据id")
    private Long sourceOrderId;

    @TableField("source_order_code")
    @ApiModelProperty("来源单据编号")
    private String sourceOrderCode;

    @TableField("source_order_by")
    @ApiModelProperty("来源单据制单人")
    private String sourceOrderBy;
    /**
     * 是否结束；1：否，2：是
     */
    @TableField("is_finish")
    @ApiModelProperty("是否结束；1：否，2：是")
    private Integer isFinish;
    /**
     * 是否盈亏处理；1：否，2：是
     */
    @TableField("is_generate")
    @ApiModelProperty("是否盈亏处理；1：否，2：是")
    private Integer isGenerate;

    @TableField("remark")
    @ApiModelProperty("盘点说明")
    private String remark;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField("checker_name")
    @ApiModelProperty("盘点人姓名，以'，'分隔")
    private String checkerName;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

}
