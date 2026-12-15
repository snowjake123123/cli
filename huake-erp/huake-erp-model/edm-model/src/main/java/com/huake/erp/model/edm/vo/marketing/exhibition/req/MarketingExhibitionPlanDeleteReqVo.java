package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 参展计划删除入参。
 *
 * @author sunxk
 */
@Data
@ApiModel("参展计划删除入参")
public class MarketingExhibitionPlanDeleteReqVo {

    @ApiModelProperty("参展计划ID")
    private Long id;
}
