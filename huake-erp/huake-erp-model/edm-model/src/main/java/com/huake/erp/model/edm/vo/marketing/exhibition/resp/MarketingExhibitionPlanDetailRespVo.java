package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanBudget;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanProvider;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlanStaff;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 参展计划详情返参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MarketingExhibitionPlanDetailRespVo", description = "参展计划详情返参")
public class MarketingExhibitionPlanDetailRespVo extends MarketingExhibitionPlanPageRespVo {

    @ApiModelProperty("参展人员")
    private List<MarketingExhibitionPlanStaff> staffList;

    @ApiModelProperty("费用预算")
    private List<MarketingExhibitionPlanBudget> budgetList;

    @ApiModelProperty("服务商")
    private List<MarketingExhibitionPlanProvider> providerList;

    @ApiModelProperty("参展展会届次")
    private MarketingExhibitionSessionDetailRespVo sessionDetail;

}
