package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 库存盘点计划基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ToString
@ApiModel("计划基础信息实体类")
public class WmsInventoryCheckPlanBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6332462872921505675L;

    /**
     * 计划单id
     */
    @ApiModelProperty("计划单id,新增忽略")
    private Long planId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String planCode;
    /**
     * 盘点日期
     */
    @ApiModelProperty("盘点日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date stockDate;
    /**
     * 计划名称
     */
    @ApiModelProperty("计划名称")
    @NotBlank(message = "{NotBlank.WmsInventoryCheckPlanBaseVo.planName}")
    private String planName;
    /**
     * 计划单状态
     */
    @ApiModelProperty("计划单状态；1：未生成，2：已生成")
    private Integer planState;
    /**
     * 仓库主管id
     */
    @ApiModelProperty("仓库主管id")
    private Long warehouseLeader;
    /**
     * 仓库主管姓名
     */
    @ApiModelProperty("仓库主管姓名")
    private String warehouseLeaderName;
    /**
     * 盘点方式;1：全盘，2：按商品盘点
     */
    @ApiModelProperty("盘点方式;1：全盘，2：按商品盘点")
    @NotNull(message = "{NotNull.WmsInventoryCheckPlanBaseVo.inventoryType}")
    private Integer inventoryType;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    @NotNull(message = "{NotNull.WmsInventoryCheckPlanBaseVo.warehouseId}")
    private Long warehouseId;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 盘点说明
     */
    @ApiModelProperty("盘点说明")
    private String remark;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id，前端忽略")
    private Long orgId;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

}
