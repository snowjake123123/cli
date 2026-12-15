package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 移动端展会首页入参。
 *
 * @author sunxk
 */
@Data
@ApiModel("移动端展会首页入参")
public class MarketingExhibitionAppHomeReqVo {

    @ApiModelProperty("前端本地记忆的参展计划ID")
    private Long selectedPlanId;
}
