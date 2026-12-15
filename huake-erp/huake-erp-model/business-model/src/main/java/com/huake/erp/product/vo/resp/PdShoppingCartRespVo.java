package com.huake.erp.product.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 购物车商品响应VO
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@ApiModel(value = "PdShoppingCartRespVo", description = "购物车商品响应")
public class PdShoppingCartRespVo {

    /**
     * 购物车ID
     */
    @ApiModelProperty(value = "购物车ID", example = "1001")
    private Long cartId;

    /**
     * 产品ID（SPU ID）
     */
    @ApiModelProperty(value = "产品ID", example = "1001")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码", example = "PN-001")
    private String pdCode;

    /**
     * 产品中文名称
     */
    @ApiModelProperty(value = "产品中文名称", example = "水杨酸")
    private String pdCnName;

    /**
     * 产品英文名称
     */
    @ApiModelProperty(value = "产品英文名称", example = "Salicylic Acid")
    private String pdEnName;

    /**
     * 产品中文规格
     */
    @ApiModelProperty(value = "产品中文规格", example = "500g/瓶")
    private String specsCnName;

    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格", example = "500g/bottle")
    private String specsEnName;

    /**
     * 产品中文型号
     */
    @ApiModelProperty(value = "产品中文型号", example = "SA-500")
    private String pdCnModel;

    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号", example = "SA-500")
    private String pdEnModel;

    /**
     * 品牌名称
     */
    @ApiModelProperty(value = "品牌名称", example = "华科")
    private String brandName;

    /**
     * 计量单位
     */
    @ApiModelProperty(value = "计量单位", example = "瓶")
    private String meterUnitName;

    /**
     * 原产国
     */
    @ApiModelProperty(value = "原产国", example = "中国")
    private String countryName;

    /**
     * 原产地
     */
    @ApiModelProperty(value = "原产地", example = "江苏")
    private String placeOfOrigin;

    /**
     * 单价
     */
    @ApiModelProperty(value = "单价", example = "99.99")
    private BigDecimal price;

    /**
     * SKU编码（扫码获取）
     */
    @ApiModelProperty(value = "SKU编码", example = "SKU-001")
    private String skuCode;

    /**
     * 备注信息
     */
    @ApiModelProperty(value = "备注信息", example = "需要加急处理")
    private String remark;

    /**
     * 是否有备注：0-无，1-有
     */
    @ApiModelProperty(value = "是否有备注：0-无，1-有", example = "1")
    private Integer hasRemark;

    /**
     * 购买数量
     */
    @ApiModelProperty(value = "购买数量", example = "10")
    @BigDecimalCustomize(scale = 6)
    private BigDecimal quantity;

    /**
     * 排序号
     */
    @ApiModelProperty(value = "排序号", example = "1")
    private Integer sortOrder;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间", example = "2024-03-09 10:00:00")
    private Date createTime;

}
