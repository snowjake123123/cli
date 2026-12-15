package com.huake.erp.edm.marketing.lead.aggregation.service;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索聚合地理归一化结果
 *
 * @author 杨海生
 * @since 2026-06-23
 */
@Getter
@Setter
@ToString
public class MarketingLeadAggregationGeoNormalizeResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 5196767489364201459L;

    private Integer regionId;

    private String regionName;

    private Long countryId;

    private String countryName;

    private Integer provinceId;

    private String provinceName;

    private Integer cityId;

    private String cityName;

    private String businessAddress;
}
