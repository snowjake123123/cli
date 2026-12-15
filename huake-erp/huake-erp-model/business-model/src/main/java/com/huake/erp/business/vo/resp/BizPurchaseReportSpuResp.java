package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 采购分析报表spu返回vo
 *
 * @author lwk
 * @date 2024/10/15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizPurchaseReportSpuResp", description = "采购分析报表spu返回vo")
public class BizPurchaseReportSpuResp extends BizPurchaseReportBaseResp {

    @Serial
    private static final long serialVersionUID = 3956489783433394265L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(name = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty("品牌id")
    private Long brandId;

    @ApiModelProperty("品牌中文名称")
    private String brandNameCn;

    @ApiModelProperty(name = "中文规格")
    private String specsCnName;

    @ApiModelProperty(name = "产品中文型号")
    private String pdCnModel;
    private List<BizPurchaseReportBaseResp> skuList;
}
