package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存调拨入库单产品仓位数量详情表(WmsTransferInProductDetail)实体类
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_transfer_in_product_detail")
@ApiModel(value = "WmsTransferInProductDetail", description = "库存调拨入库单产品仓位数量详情表")
public class WmsTransferInProductDetail extends BaseModel {

    @Serial
    private static final long serialVersionUID = 731431562741345535L;


    @ApiModelProperty("主键id")
    @TableId
    private Long id;

    @ApiModelProperty("调拨单入库id")
    private Long orderId;

    @ApiModelProperty("来源调拨出库产品行 ID")
    private Long sourceTransferProductId;

    @ApiModelProperty("来源调拨出库货源明细 ID")
    private Long sourceTransferDetailId;

    @ApiModelProperty("来源调拨出库货源稳定键")
    private String sourceLineKey;

    @ApiModelProperty("仓库id")
    @NotNull(message = "{NotNull.WmsTransferInProductDetail.warehouseId}")
    private Long warehouseId;

    @ApiModelProperty("仓位ID")
    @NotNull(message = "{NotNull.WmsTransferInProductDetail.positionId}")
    private Long positionId;

    @ApiModelProperty("仓位编码")
    @TableField(exist = false)
    private String positionCode;

    @ApiModelProperty("仓位所属区域 ID，只读回显")
    @TableField(exist = false)
    private Long warehouseAreaId;

    @ApiModelProperty("仓位所属区域名称，只读回显")
    @TableField(exist = false)
    private String warehouseAreaName;

    @ApiModelProperty("仓位所属货架 ID，只读回显")
    @TableField(exist = false)
    private Long warehouseShelfId;

    @ApiModelProperty("仓位所属货架名称，只读回显")
    @TableField(exist = false)
    private String warehouseShelfName;

    @ApiModelProperty("产品spuId")
    @NotNull(message = "{NotNull.WmsTransferInProductDetail.pdId}")
    private Long pdId;

    @ApiModelProperty("产品名称")
    @NotBlank(message = "{NotBlank.WmsTransferInProductDetail.productName}")
    private String productName;

    @ApiModelProperty("产品skuId")
    @NotNull(message = "{NotNull.WmsTransferInProductDetail.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty("来源系统批次号")
    private String sourceSystemBatchNo;

    @ApiModelProperty("来源外部批次号")
    private String sourceExternalBatchNo;

    @ApiModelProperty("调拨数量")
    @NotNull(message = "{NotNull.WmsTransferInProductDetail.transferCount}")
    private BigDecimal transferCount;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;

}

