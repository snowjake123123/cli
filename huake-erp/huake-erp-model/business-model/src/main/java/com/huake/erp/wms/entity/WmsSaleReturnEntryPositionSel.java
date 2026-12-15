package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 销售退货入库单仓位选择表
 *
 * @author kimi
 * @since 2025-09-11
 **/
@Setter
@Getter
@ToString
@TableName("wms_sale_return_entry_position_sel")
@ApiModel(value = "WmsSaleReturnEntryPositionSel", description = "销售退货入库单仓位选择表")
public class WmsSaleReturnEntryPositionSel implements Serializable {
    private static final long serialVersionUID = -1135924059587073355L;

    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long positionSelId;
    /**
     * 单据与产品的关联id
     */
    @ApiModelProperty("单据与产品的关联id")
    private Long pdRelatedId;
    /**
     * 仓位id
     */
    @ApiModelProperty("仓位id")
    private Long positionId;

    @ApiModelProperty("${column.comment}")
    private BigDecimal count;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;

    /**
     * 系统批次号。
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    /**
     * 系统批次来源类型。
     */
    @ApiModelProperty("系统批次来源类型")
    private Integer systemBatchType;

    /**
     * 外部批次号。
     */
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    /**
     * 生产日期。
     */
    @ApiModelProperty("生产日期")
    private LocalDate productionDate;

    /**
     * 失效日期。
     */
    @ApiModelProperty("失效日期")
    private LocalDate expiryDate;
    /**
     * 仓位编码
     */
    @ApiModelProperty("仓位编码")
    @NotBlank(message = "仓位编码不能为空")
    @TableField(exist = false)
    private String positionCode;

    @ApiModelProperty(value = "区域id", hidden = true)
    @TableField(exist = false)
    private Long warehouseAreaId;

    @ApiModelProperty(value = "货架id", hidden = true)
    @TableField(exist = false)
    private Long warehouseShelfId;


    @ApiModelProperty(value = "区域名称", hidden = true)
    @TableField(exist = false)
    private String warehouseAreaName;

    @ApiModelProperty(value = "货架名称", hidden = true)
    @TableField(exist = false)
    private String warehouseShelfName;

}
