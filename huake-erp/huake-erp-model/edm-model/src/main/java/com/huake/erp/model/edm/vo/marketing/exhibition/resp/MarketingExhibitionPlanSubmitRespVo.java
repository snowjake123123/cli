package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 参展计划提交返参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MarketingExhibitionPlanSubmitRespVo extends MarketingExhibitionPlanSaveRespVo {

    @ApiModelProperty("计划状态")
    private Integer planStatus;

    @ApiModelProperty("审批状态")
    private Integer approvalStatus;
}
