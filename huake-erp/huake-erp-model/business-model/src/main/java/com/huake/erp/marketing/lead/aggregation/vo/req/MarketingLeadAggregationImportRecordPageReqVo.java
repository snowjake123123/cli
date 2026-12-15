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
 * 线索聚合导入记录分页入参
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "MarketingLeadAggregationImportRecordPageReqVo", description = "线索聚合导入记录分页入参")
public class MarketingLeadAggregationImportRecordPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -623871215932926645L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("导入结果")
    private List<Integer> resultStatusList;

    @ApiModelProperty("来源平台")
    private List<Integer> sourcePlatformList;

    @ApiModelProperty("导入时间排序：0倒序 1正序")
    private Integer importTimeSortMark;
}
