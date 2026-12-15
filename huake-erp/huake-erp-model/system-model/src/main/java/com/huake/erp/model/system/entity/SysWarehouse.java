package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 仓库信息表(sys_warehouse)实体类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-22
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_warehouse")
@ApiModel(value = "sysWarehouse", description = "仓库信息实体")
public class SysWarehouse extends BaseModel {

    @Serial
    private static final long serialVersionUID = -5587669350582460001L;

    /**
     * 仓库id
     */
    @TableId(value = "warehouse_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    @TableField(value = "warehouse_name")
    @NotBlank(message = "{NotBlank.SysWarehouse.warehouseName}")
    private String warehouseName;

    /**
     * 仓库编码
     */
    @TableField(value = "warehouse_code")
    @ApiModelProperty("仓库编码")
    private String warehouseCode;

    /**
     * 仓库状态 0启用1禁用
     */
    @TableField(value = "warehouse_status")
    @ApiModelProperty("仓库状态 0启用1禁用")
    private Integer warehouseStatus;

    /**
     * 仓库类型 1-标准 2-赠品 3-次品 4-直发仓库
     */
    @ApiModelProperty("仓库类型 1-标准 2-赠品 3-次品 4-直发仓库")
    private Integer warehouseType;

    /**
     * 分管部门id
     */
    @NotNull(message = "{NotNull.SysWarehouse.deptId}")
    @TableField(value = "dept_id")
    @ApiModelProperty("分管部门id")
    private Long deptId;

    /**
     * 仓库主管id
     */
    @TableField(value = "warehouse_leader")
    @ApiModelProperty("仓库主管id")
    private Long warehouseLeader;

    /**
     * 是否启用仓位管理0启用1禁用
     */
    @TableField(value = "position_management")
    @ApiModelProperty("是否启用仓位管理0启用1禁用")
    private Integer positionManagement;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @TableField("remarks")
    private String remarks;

    /**
     * 组织id
     */
    @TableField(value = "org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 是否显示 0不显示 1显示
     */
    @TableField(value = "is_show")
    @ApiModelProperty("是否显示 0不显示 1显示")
    private Boolean isShow;

}
