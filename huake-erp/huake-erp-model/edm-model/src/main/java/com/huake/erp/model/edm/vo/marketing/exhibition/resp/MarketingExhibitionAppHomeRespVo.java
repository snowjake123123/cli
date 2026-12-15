package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 移动端展会首页返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("移动端展会首页返参")
public class MarketingExhibitionAppHomeRespVo {

    @ApiModelProperty("当前默认参展计划")
    private MarketingExhibitionAppPlanCardRespVo currentPlan;

    @ApiModelProperty("今日拜访记录数")
    private Integer todayVisitCount;

    @ApiModelProperty("当前计划拜访记录总数")
    private Integer totalVisitCount;
}
