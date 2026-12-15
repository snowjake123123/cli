package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 参展计划保存返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("参展计划保存返参")
public class MarketingExhibitionPlanSaveRespVo {

    @ApiModelProperty("参展计划ID")
    private Long id;

    @ApiModelProperty("计划编号")
    private String planCode;
}
