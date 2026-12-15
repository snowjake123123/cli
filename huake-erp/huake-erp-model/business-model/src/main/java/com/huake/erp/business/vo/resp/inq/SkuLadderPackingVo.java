package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * SkuLadderPackingVo(SkuLadderPackingVo)实体类
 *
 * @author kimi
 * @since 2026-06-29
 */
@Data
@ApiModel(value = "SkuLadderPackingVo", description = "SkuLadderPackingVo")
public class SkuLadderPackingVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    @ApiModelProperty(value = "sku产品id")
    private Long skuPdId;
    @ApiModelProperty(value = "报价阶梯信息（产品档案pd_price_sku）")
    private List<PdPriceSku> ladderList;
    @ApiModelProperty(value = "报价包装信息（产品档案pd_package）")
    private List<PdPackage> packageList;
}
