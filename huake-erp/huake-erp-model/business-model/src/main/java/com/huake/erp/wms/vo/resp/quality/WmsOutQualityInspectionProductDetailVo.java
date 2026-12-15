package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 出库检验单商品详细信息
 *
 * @author heyangyang
 * @since 2023-04-27
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOutQualityInspectionProductDetailVo", description = "出库检验单商品详细信息")
public class WmsOutQualityInspectionProductDetailVo extends WmsOutQualityInspectionProduct {

    @Serial
    private static final long serialVersionUID = -7673250686296092368L;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    /**
     * 产品编号
     */
    @ApiModelProperty("产品编号")
    private String pdCode;

    /**
     * 产品缩略图
     */
    @ApiModelProperty("产品缩略图")
    private String pdMainPath;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String pdCnName;
    /**
     * 产品型号
     */
    @ApiModelProperty("产品型号")
    private String pdCnModel;
    /**
     * 产品规格
     */
    @ApiModelProperty("产品规格")
    private String specsCnName;

    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

}
