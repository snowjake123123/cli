package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;


/**
 * 产品spu树vo
 *
 * @author xiaokang
 * @since 2024-09-04
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PdSpuTreeVo", description = "产品树")
public class PdSpuTreeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1525741020907393145L;

    @ApiModelProperty(value = "产品SPU-ID")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "sku列表")
    private List<PdSkuRespVo> skuList;

}
