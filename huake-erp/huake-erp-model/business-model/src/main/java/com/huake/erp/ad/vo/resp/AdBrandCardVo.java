package com.huake.erp.ad.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 广告台账品牌卡片VO（PRD 4.2.3：品牌视图只显示品牌名称、资源数量、合同金额）
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@Setter
@ToString
@ApiModel("广告台账品牌卡片")
public class AdBrandCardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("品牌名称（GAMICOS/GALOCE/GAIMC）")
    private String brandProduct;

    @ApiModelProperty("资源数量")
    private Integer resourceCount;

    @ApiModelProperty("合同金额（费用金额合计）")
    private BigDecimal contractAmount;
}
