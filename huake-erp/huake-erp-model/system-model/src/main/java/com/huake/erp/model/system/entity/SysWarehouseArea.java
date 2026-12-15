package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 仓库区域表
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "sys_warehouse_area")
@ApiModel(value = "SysWarehouseArea对象", description = "仓库区域表")
public class SysWarehouseArea implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "warehouse_area_id", type = IdType.ASSIGN_ID)
    private Long warehouseAreaId;

    /**
     * 仓库id
     */
    @ApiModelProperty(value = "仓库id")
    private Long warehouseId;

    /**
     * 区域编码
     */
    @ApiModelProperty(value = "区域编码")
    @Size(max = 2, message = "{Size.SysWarehouseArea.areaCode}")
    @NotBlank(message = "{NotBlank.SysWarehouseArea.areaCode}")
    private String areaCode;

    /**
     * 区域名称
     */
    @ApiModelProperty(value = "区域名称")
    private String areaName;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
