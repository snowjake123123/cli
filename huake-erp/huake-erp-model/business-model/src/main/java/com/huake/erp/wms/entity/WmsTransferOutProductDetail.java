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

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存调拨出库单产品仓位数量详情表(WmsTransferOutProductDetail)实体类
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_transfer_out_product_detail")
@ApiModel(value = "WmsTransferOutProductDetail", description = "库存调拨出库单产品仓位数量详情表")
public class WmsTransferOutProductDetail extends BaseModel {

    @Serial
    private static final long serialVersionUID = 950832244229036626L;


    @ApiModelProperty("主键id")
    @TableId
    private Long id;

    @ApiModelProperty("库存调拨出库单id")
    private Long orderId;

    @ApiModelProperty("调拨出库货源稳定键")
    private String lineKey;

    @ApiModelProperty("调出仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓位id")
    @NotNull(message = "{NotNull.WmsTransferOutProductDetail.positionId}")
    private Long positionId;
    @TableField(exist = false)
    private String positionCode;

    @ApiModelProperty("产品spuId")
    @NotNull(message = "{NotNull.WmsTransferOutProductDetail.pdId}")
    private Long pdId;

    @ApiModelProperty("产品名称")
    private String productName;

    @ApiModelProperty("产品skuId")
    @NotNull(message = "{NotNull.WmsTransferOutProductDetail.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty("来源系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("来源系统批次类型")
    private Integer systemBatchType;

    @ApiModelProperty("来源外部批次号")
    private String externalBatchNo;

    @ApiModelProperty("调拨数量")
    @NotNull(message = "{NotNull.WmsTransferOutProductDetail.transferCount}")
    private BigDecimal transferCount;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;

}

