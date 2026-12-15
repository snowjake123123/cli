package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 移动端拜访列表入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("移动端拜访列表入参")
public class MarketingExhibitionAppVisitPageReqVo extends PageVO {

    @ApiModelProperty("前端本地记忆的参展计划ID")
    private Long selectedPlanId;
}
