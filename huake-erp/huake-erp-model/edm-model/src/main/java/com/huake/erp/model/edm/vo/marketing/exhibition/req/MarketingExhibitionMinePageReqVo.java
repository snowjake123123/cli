package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 我的展会分页入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("我的展会分页入参")
public class MarketingExhibitionMinePageReqVo extends MarketingExhibitionPageReqVo {

    @ApiModelProperty("国家/城市漏斗选中的地点值集合，城市ID表示具体地点，-1表示空值")
    private List<Long> locationCityIds;
}
