package com.huake.erp.marketing.lead.aggregation.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合导入记录统计响应
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationImportRecordStatRespVo", description = "线索聚合导入记录统计响应")
public class MarketingLeadAggregationImportRecordStatRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8334258885515944336L;

    @ApiModelProperty("总计")
    private Long totalCount;

    @ApiModelProperty("成功")
    private Long successCount;

    @ApiModelProperty("重复")
    private Long duplicateCount;

    @ApiModelProperty("失败")
    private Long failedCount;

    @ApiModelProperty("分配失败")
    private Long assignFailedCount;
}
