package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 委外出库抽屉spu信息
 *
 * @author heyangyang
 * @since 2025-08-26
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingOutboundMaterialSpu对象", description = "委外出库抽屉spu信息")
public class PmOutsourcingOutboundMaterialSpuVo implements Serializable {

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(name = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "合格数量")
    private BigDecimal qualifiedNum;

    @ApiModelProperty(value = "打包产品数量")
    private BigDecimal packingNum;

    @ApiModelProperty(value = "包裹编号")
    private String parcelGroupCode;

    @ApiModelProperty(value = "打包状态 0 未打包、1 部分打包、2 已打包")
    private Integer packingStatus;

    @ApiModelProperty(value = "销售单号")
    private String saleCode;

    @ApiModelProperty("产品缩略图")
    private String pdMainPath;

    @ApiModelProperty(value = "sku信息")
    private List<PmOutsourcingOutboundMaterialSkuVo> skuList;

}
