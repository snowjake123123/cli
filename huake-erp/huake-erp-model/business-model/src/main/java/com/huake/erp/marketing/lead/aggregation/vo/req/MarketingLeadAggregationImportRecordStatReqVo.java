package com.huake.erp.marketing.lead.aggregation.vo.req;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合导入记录统计入参
 *
 * @author 杨海生
 * @since 2026-06-18
 */
@Getter
@Setter
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
@ApiModel(value = "MarketingLeadAggregationImportRecordStatReqVo", description = "线索聚合导入记录统计入参")
public class MarketingLeadAggregationImportRecordStatReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5239117693021031182L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;
}
