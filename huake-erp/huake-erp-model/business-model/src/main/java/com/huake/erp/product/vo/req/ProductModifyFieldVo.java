package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.product.entity.PdPriceSpu;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * 产品档案批量修改 入参
 *
 * @author jiangzc
 * @since 2023-02-08
 */
@Getter
@Setter
public class ProductModifyFieldVo {

    /**
     * id主键的集合
     */
    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.ProductModifyFieldVo.productIds}")
    @Size(min = 1, message = "{Size.ProductModifyFieldVo.productIds}")
    private List<Long> productIds;

    /**
     *
     */
    @ApiModelProperty(value = "产品分类id集合")
    private List<Long> categoryIds;

    /**
     * 品牌id
     */
    @ApiModelProperty(value = "品牌id")
    private Long brandId;

    /**
     * 增值税率 -调用辅助资料
     */
    @ApiModelProperty(value = "增值税率 -调用辅助资料 数值类型")
    private BigDecimal valueAddedTax;

    /**
     * 退税率 -调用辅助资料
     */
    @ApiModelProperty(value = "退税率 -调用辅助资料 数值类型")
    private BigDecimal taxRefundRate;

    /**
     * 计量单位
     */
    @ApiModelProperty(value = "计量单位")
    @FieldName(value = "计量单位", plateName = PlateNameEnum.DETAIL)
    private String meterUnitName;

    /**
     * 计量单位英文名：前端所选行的英文名，与中文名组成复合键解析单位，中文名重名时用于消歧，不落库
     */
    @ApiModelProperty(value = "计量单位英文名")
    private String meterUnitEnName;

    /**
     * 海关计量单位
     */
    @FieldName(value = "海关计量单位", plateName = PlateNameEnum.DETAIL)
    @ApiModelProperty(value = "海关计量单位")
    private String customsUnitName;
    /**
     * 分类
     */
    @ApiModelProperty("产品分类")
    @FieldName(value = "产品分类", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String categoryName;

    /**
     * 默认仓库id
     */
    @ApiModelProperty(value = "默认仓库id")
    private Long warehouseId;

    /**
     * 是否启用效期管理
     */
    @ApiModelProperty(value = "是否启用效期管理: 0 否 1 是")
    private Integer expiryEnabled;

    @ApiModelProperty("指导价")
    private List<PdPriceSpu> pdPriceSpu;
}
