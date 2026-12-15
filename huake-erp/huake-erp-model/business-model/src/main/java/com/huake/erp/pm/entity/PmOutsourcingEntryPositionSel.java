package com.huake.erp.pm.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 委外入库单仓位选择表(PmOutsourcingEntryPositionSel)实体类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "pm_outsourcing_entry_position_sel")
@ApiModel(value = "PmOutsourcingEntryPositionSel", description = "委外入库单仓位选择表-实体类")
public class PmOutsourcingEntryPositionSel implements Serializable {
    private static final long serialVersionUID = -39663313743817947L;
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
     * 仓位id。
     *
     * <p>非必填：仓库未启用仓位管理时可只录入仓库级外部批次，不传仓位id，保存时后端归一为 0；
     * 启用仓位管理的仓库由服务层校验必填且大于 0。</p>
     */
    @ApiModelProperty("仓位id；未启用仓位管理时不传，保存时归一为0")
    private Long positionId;

    /**
     * 系统批次号
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    /**
     * 系统批次来源类型
     */
    @ApiModelProperty("系统批次来源类型")
    private Integer systemBatchType;

    @ApiModelProperty("父入库实际实收批次稳定键")
    private String sourceReceiptBatchKey;

    /**
     * 外部批次号
     */
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    /**
     * 生产日期
     */
    private LocalDate productionDate;

    /**
     * 失效日期
     */
    private LocalDate expiryDate;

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
     * 仓位编码
     */
    @ApiModelProperty("仓位编码")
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

