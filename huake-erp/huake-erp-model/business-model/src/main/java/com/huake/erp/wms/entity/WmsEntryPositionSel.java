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

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 入库单仓位选择表
 *
 * @author kimi
 * @since 2023-04-06
 **/
@Setter
@Getter
@ToString
@TableName("wms_entry_position_sel")
@ApiModel(value = "WmsEntryPositionSel", description = "入库单仓位选择表")
public class WmsEntryPositionSel implements Serializable {
    private static final long serialVersionUID = -1135924059587073355L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long positionSelId;
    /**
     * 单据与产品的关联id
     */
    @ApiModelProperty("单据与产品的关联id")
    private Long orderRelatedId;
    /**
     * 仓位id。
     *
     * <p>非必填：仓库未启用仓位管理时可只录入仓库级外部批次，不传仓位id，保存时后端归一为 0；
     * 启用仓位管理的仓库由服务层校验必填且大于 0。</p>
     */
    @ApiModelProperty("仓位id；未启用仓位管理时不传，保存时归一为0")
    private Long positionId;
    /**
     * 仓位编码
     */
    @ApiModelProperty("仓位编码")
    @TableField(exist = false)
    private String positionCode;

    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    @ApiModelProperty("继承的系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("继承的系统批次来源类型")
    private Integer systemBatchType;

    @ApiModelProperty("父入库实际实收批次稳定键")
    private String sourceReceiptBatchKey;

    @ApiModelProperty("生产日期")
    private java.time.LocalDate productionDate;

    @ApiModelProperty("失效日期")
    private java.time.LocalDate expiryDate;

    @ApiModelProperty("存储数量")
    @NotNull(message = "{NotNull.WmsEntryPositionSel.count}")
    private BigDecimal count;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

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
