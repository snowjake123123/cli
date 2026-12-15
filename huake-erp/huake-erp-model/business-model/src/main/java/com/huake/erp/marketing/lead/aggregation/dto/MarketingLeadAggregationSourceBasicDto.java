package com.huake.erp.marketing.lead.aggregation.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 线索聚合来源基础配置处理参数
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
public class MarketingLeadAggregationSourceBasicDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 9173141514670772740L;

    private String sourceName;

    private Integer importTarget;

    private List<Long> assignUserIds;

    private List<Long> publicDeptIds;

    private Long sourceAuxId;

    private Integer customerLevel;

    private Long personChargeId;

    private Long traceStatus;

    private Long orgId;

    private Long excludeSourceId;
}
