package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 期初库存单价重置记录(WmsInvPriceResetRecord)实体类
 *
 * @author kimi
 * @since 2024-05-13
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_inv_price_reset_record")
@ApiModel(value = "WmsInvPriceResetRecord", description = "期初库存单价重置记录-实体类")
public class WmsInvPriceResetRecord implements Serializable {
    private static final long serialVersionUID = 433413538201834469L;
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long skuPdId;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 变更前单价
     */
    @ApiModelProperty("变更前单价")
    private BigDecimal beforePrice;
    /**
     * 变更后单价
     */
    @ApiModelProperty("变更后单价")
    private BigDecimal afterPrice;
    /**
     * 变更人
     */
    @ApiModelProperty("变更人")
    private Long createBy;
    /**
     * 变更人姓名
     */
    @ApiModelProperty("变更人姓名")
    private String createName;
    /**
     * 变更时间
     */
    @ApiModelProperty("变更时间")
    @JsonFormat(pattern = "yyyy/MM/dd", timezone = "GMT+8")
    private Date createTime;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}

