package com.huake.erp.marketing.lead.aggregation.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 线索聚合来源分页查询入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "MarketingLeadAggregationSourcePageReqVo", description = "线索聚合来源分页查询入参")
public class MarketingLeadAggregationSourcePageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 5646085955104593902L;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("来源平台")
    private List<Integer> sourcePlatforms;

    @ApiModelProperty("导入至")
    private List<Integer> importTargets;

    @ApiModelProperty("连接状态：0未连接 1正常 2异常")
    private List<Integer> connectionStatusList;

    @ApiModelProperty("最近导入时间排序：0倒序 1正序")
    private Integer lastImportTimeSortMark;

    @ApiModelProperty(value = "关键字匹配的来源平台", hidden = true)
    private List<Integer> keywordSourcePlatforms;
}
