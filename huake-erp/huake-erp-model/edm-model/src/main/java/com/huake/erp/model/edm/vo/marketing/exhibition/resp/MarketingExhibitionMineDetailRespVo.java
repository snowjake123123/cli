package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 我的展会详情返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会详情返参")
public class MarketingExhibitionMineDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4195339178631374810L;

    @ApiModelProperty("展会详情")
    private MarketingExhibitionDetailRespVo exhibition;

    @ApiModelProperty("服务商列表")
    private List<MarketingExhibitionMineProviderRespVo> providers;
}
