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
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * 库存调拨出库单产品信息表(WmsTransferOutProduct)实体类
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "wms_transfer_out_product")
@ApiModel(value = "WmsTransferOutProduct", description = "库存调拨出库单产品信息表")
public class WmsTransferOutProduct extends BaseModel {

    @Serial
    private static final long serialVersionUID = -62942962107331762L;


    @ApiModelProperty("主键id")
    @TableId
    private Long id;

    @ApiModelProperty("库存调拨出库单id")
    private Long orderId;

    @ApiModelProperty("产品spuId")
    @NotNull(message = "{NotNull.WmsTransferOutProduct.pdId}")
    private Long pdId;

    @ApiModelProperty("产品名称")
    @NotBlank(message = "{NotBlank.WmsTransferOutProduct.productName}")
    private String productName;

    @ApiModelProperty("产品skuId")
    @NotNull(message = "{NotNull.WmsTransferOutProduct.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty("计划调拨总数量")
    @NotNull(message = "{NotNull.WmsTransferOutProduct.planTransferCount}")
    private BigDecimal planTransferCount;

    @ApiModelProperty("实际调拨总数量")
    private BigDecimal realTransferCount;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;
    @TableField(exist = false)
    @NotEmpty(message = "调出仓位信息不能为空")
    private List<WmsTransferOutProductDetail> details;
}

