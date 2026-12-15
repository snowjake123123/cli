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
 * 仓库货架表
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "sys_warehouse_shelf")
@ApiModel(value = "SysWarehouseShelf对象", description = "仓库货架表")
public class SysWarehouseShelf implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "warehouse_shelf_id", type = IdType.ASSIGN_ID)
    private Long warehouseShelfId;

    /**
     * 仓库区域id
     */
    @ApiModelProperty(value = "仓库区域id")
    private Long warehouseAreaId;

    /**
     * 货架编码
     */
    @ApiModelProperty(value = "货架编码")
    @Size(max = 2, message = "{Size.SysWarehouseShelf.shelfCode}")
    @NotBlank(message = "{NotBlank.SysWarehouseShelf.shelfCode}")
    private String shelfCode;

    /**
     * 货架名称
     */
    @ApiModelProperty(value = "货架名称")
    private String shelfName;

    /**
     * 货架层数
     */
    @ApiModelProperty(value = "货架层数")
    private Integer layer;

    /**
     * 货架个数
     */
    @ApiModelProperty(value = "货架个数")
    private Integer number;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
