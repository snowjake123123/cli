package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * 库存-出库记录(WmsInvObdRecord)表实体类
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "wms_inv_obd_record")
@ApiModel(value = "WmsInvObdRecord", description = "库存-出库记录")
public class WmsInvObdRecord extends WmsInvRecord {
    @Serial
    private static final long serialVersionUID = 804246555565840466L;

    @TableId(value = "obd_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long obdId;

    @ApiModelProperty(value = "入库单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "入库成本")
    private BigDecimal cost;

    @ApiModelProperty(value = "冻结记录ID")
    private Long frzId;

    @ApiModelProperty(value = "入库记录ID")
    private Long ibdId;

    @ApiModelProperty(value = "剩余可用库存")
    private BigDecimal remnantAvlCount;

    @ApiModelProperty(value = "剩余库存")
    private BigDecimal remnantInvCount;

    @ApiModelProperty(value = "源单单号")
    private String saleOrderCode;

    @ApiModelProperty(value = "记录状态，0正常1锁定中2已作废")
    private Integer recordStatus;

    @ApiModelProperty(value = "冲回时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Timestamp rushBackTime;

    @ApiModelProperty(value = "冲回后剩余库存")
    @TableField("rush_back_remnant_inv_count")
    private BigDecimal rushBackRemnantInvCount;

    @ApiModelProperty(value = "冲回后剩余可用库存")
    @TableField("rush_back_remnant_avl_count")
    private BigDecimal rushBackRemnantAvlCount;
}

