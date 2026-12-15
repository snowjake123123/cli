package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * sys_warehouse_position
 *
 * @author heyangyang
 * @version 1.0
 * @since 2022-11-23
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_warehouse_position")
public class SysWarehousePosition implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 仓位编码
     */
    private String positionCode;
    /**
     * 对应仓库id
     */
    private Long warehouseId;

    /**
     * 对应区域id
     */
    private Long warehouseAreaId;

    /**
     * 对应货架id
     */
    private Long warehouseShelfId;

    /**
     * 层级
     */
    private Integer layer;

    /**
     * 是否启用 0 启用 1 禁用
     */
    private Integer status;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;
}
