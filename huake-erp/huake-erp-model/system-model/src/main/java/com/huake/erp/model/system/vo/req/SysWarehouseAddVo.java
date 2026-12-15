package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * @author code-y
 * @version 1.0
 * @since 2022-11-23
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehouseAddVo", description = "新增仓库Vo对象")
public class SysWarehouseAddVo implements Serializable {

    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    @NotBlank(message = "{NotBlank.SysWarehouseAddVo.warehouseName}")
    private String warehouseName;

    /**
     * 仓库编码
     */
    @ApiModelProperty("仓库编码")
    private String warehouseCode;

    /**
     * 仓库状态 0启用1禁用
     */
    @ApiModelProperty("仓库状态 0启用1禁用")
    private Integer warehouseStatus;

    /**
     * 分管部门id
     */
    @ApiModelProperty("分管部门id")
    @NotNull(message = "{NotNull.SysWarehouseAddVo.deptId}")
    private Long deptId;

    /**
     * 仓库主管id
     */
    @ApiModelProperty("仓库主管id")
    private Long warehouseLeader;

    /**
     * 是否启用仓位管理0启用1禁用
     */
    @ApiModelProperty("是否启用仓位管理0启用1禁用")
    private Integer positionManagement;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;


}
