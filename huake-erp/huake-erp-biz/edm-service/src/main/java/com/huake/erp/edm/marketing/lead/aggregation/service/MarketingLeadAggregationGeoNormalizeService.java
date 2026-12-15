package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.system.dto.SysGeographicalMatchDto;
import com.huake.erp.system.service.SysGeographicalAreaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 线索聚合地理归一化服务
 *
 * @author 杨海生
 * @since 2026-06-23
 */
@Service
public class MarketingLeadAggregationGeoNormalizeService {

    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;

    public MarketingLeadAggregationGeoNormalizeResult normalize(MarketingLeadAggregationStandardLeadDto standardLead) {
        MarketingLeadAggregationGeoNormalizeResult result = initResult(standardLead);
        if (Objects.isNull(standardLead)) {
            return result;
        }

        boolean douyinLaike = isDouyinLaike(standardLead);
        String rawCountryName = resolveCountryName(standardLead, douyinLaike);
        String rawProvinceName = resolveProvinceName(standardLead, douyinLaike);
        String rawCityName = resolveCityName(standardLead, douyinLaike);

        SysGeographicalMatchDto countryMatch = matchCountry(rawCountryName);
        applyMatch(result, countryMatch);

        SysGeographicalMatchDto provinceMatch = matchProvince(rawProvinceName, result.getCountryId());
        applyMatch(result, provinceMatch);

        SysGeographicalMatchDto cityMatch = matchCity(rawCityName, toLong(result.getProvinceId()), result.getCountryId());
        applyMatch(result, cityMatch);
        return result;
    }

    private SysGeographicalMatchDto matchCountry(String countryName) {
        if (StrUtil.isNotBlank(countryName)) {
            return sysGeographicalAreaService.matchCountryByName(countryName);
        }
        return null;
    }

    private SysGeographicalMatchDto matchProvince(String provinceName, Long countryId) {
        if (StrUtil.isNotBlank(provinceName)) {
            return sysGeographicalAreaService.matchProvinceByName(provinceName, countryId);
        }
        return null;
    }

    private SysGeographicalMatchDto matchCity(String cityName, Long provinceId, Long countryId) {
        if (StrUtil.isNotBlank(cityName)) {
            return sysGeographicalAreaService.matchCityByName(cityName, provinceId, countryId);
        }
        return null;
    }

    private Long toLong(Integer value) {
        return Objects.nonNull(value) ? value.longValue() : null;
    }

    private void applyMatch(MarketingLeadAggregationGeoNormalizeResult result, SysGeographicalMatchDto matchDto) {
        if (Objects.isNull(matchDto)) {
            return;
        }
        fillRegion(result, matchDto);
        fillCountry(result, matchDto);
        fillProvince(result, matchDto);
        fillCity(result, matchDto);
    }

    private void fillRegion(MarketingLeadAggregationGeoNormalizeResult result, SysGeographicalMatchDto matchDto) {
        if (Objects.nonNull(matchDto.getRegionId())) {
            result.setRegionId(Math.toIntExact(matchDto.getRegionId()));
        }
        if (StrUtil.isNotBlank(matchDto.getRegionName())) {
            result.setRegionName(matchDto.getRegionName());
        }
    }

    private void fillCountry(MarketingLeadAggregationGeoNormalizeResult result, SysGeographicalMatchDto matchDto) {
        if (Objects.nonNull(matchDto.getCountryId())) {
            result.setCountryId(matchDto.getCountryId());
        }
        if (StrUtil.isNotBlank(matchDto.getCountryName())) {
            result.setCountryName(matchDto.getCountryName());
        }
    }

    private void fillProvince(MarketingLeadAggregationGeoNormalizeResult result, SysGeographicalMatchDto matchDto) {
        if (Objects.nonNull(matchDto.getProvinceId())) {
            result.setProvinceId(Math.toIntExact(matchDto.getProvinceId()));
        }
        if (StrUtil.isNotBlank(matchDto.getProvinceName())) {
            result.setProvinceName(matchDto.getProvinceName());
        }
    }

    private void fillCity(MarketingLeadAggregationGeoNormalizeResult result, SysGeographicalMatchDto matchDto) {
        if (Objects.nonNull(matchDto.getCityId())) {
            result.setCityId(Math.toIntExact(matchDto.getCityId()));
        }
        if (StrUtil.isNotBlank(matchDto.getCityName())) {
            result.setCityName(matchDto.getCityName());
        }
    }

    private MarketingLeadAggregationGeoNormalizeResult initResult(MarketingLeadAggregationStandardLeadDto standardLead) {
        MarketingLeadAggregationGeoNormalizeResult result = new MarketingLeadAggregationGeoNormalizeResult();
        if (Objects.isNull(standardLead)) {
            return result;
        }
        boolean douyinLaike = isDouyinLaike(standardLead);
        result.setBusinessAddress(resolveBusinessAddress(standardLead, douyinLaike));
        return result;
    }

    private String resolveBusinessAddress(MarketingLeadAggregationStandardLeadDto standardLead, boolean douyinLaike) {
        if (isFeiyuCrm(standardLead)) {
            // 飞鱼经营地址要求保留原始 address，不拼接省市区。
            return trimToNull(standardLead.getDetailAddress());
        }
        return buildBusinessAddress(resolveCountyName(standardLead, douyinLaike), standardLead.getDetailAddress());
    }

    private boolean isFeiyuCrm(MarketingLeadAggregationStandardLeadDto standardLead) {
        return Objects.nonNull(standardLead)
                && MarketingLeadAggregationSourcePlatformEnum.FEIYU_CRM.getCode().equals(standardLead.getSourcePlatform());
    }

    private boolean isDouyinLaike(MarketingLeadAggregationStandardLeadDto standardLead) {
        return Objects.nonNull(standardLead)
                && MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.getCode().equals(standardLead.getSourcePlatform());
    }

    private String resolveCountryName(MarketingLeadAggregationStandardLeadDto standardLead, boolean douyinLaike) {
        if (douyinLaike) {
            return null;
        }
        return trimToNull(standardLead.getCountryName());
    }

    private String resolveProvinceName(MarketingLeadAggregationStandardLeadDto standardLead, boolean douyinLaike) {
        if (!douyinLaike) {
            return trimToNull(standardLead.getProvinceName());
        }
        return firstNonBlank(rawFieldValue(standardLead, "auto_province_name"),
                standardLead.getProvinceName(), rawFieldValue(standardLead, "province_name"));
    }

    private String resolveCityName(MarketingLeadAggregationStandardLeadDto standardLead, boolean douyinLaike) {
        if (!douyinLaike) {
            return trimToNull(standardLead.getCityName());
        }
        return firstNonBlank(rawFieldValue(standardLead, "auto_city_name"),
                standardLead.getCityName(), rawFieldValue(standardLead, "city_name"));
    }

    private String resolveCountyName(MarketingLeadAggregationStandardLeadDto standardLead, boolean douyinLaike) {
        if (!douyinLaike) {
            return trimToNull(standardLead.getCountyName());
        }
        return firstNonBlank(standardLead.getCountyName(), rawFieldValue(standardLead, "county_name"),
                rawFieldValue(standardLead, "country_name"));
    }

    private String rawFieldValue(MarketingLeadAggregationStandardLeadDto standardLead, String fieldName) {
        if (Objects.isNull(standardLead) || standardLead.getRawFieldMap() == null) {
            return null;
        }
        Object value = standardLead.getRawFieldMap().get(fieldName);
        if (Objects.isNull(value)) {
            return null;
        }
        String trimValue = StrUtil.trim(String.valueOf(value));
        return StrUtil.equalsIgnoreCase(trimValue, "null") ? null : trimValue;
    }

    private String buildBusinessAddress(String countyName, String detailAddress) {
        String trimCountyName = trimToNull(countyName);
        String trimDetailAddress = trimToNull(detailAddress);
        if (StrUtil.isBlank(trimCountyName)) {
            return trimDetailAddress;
        }
        if (StrUtil.isBlank(trimDetailAddress)) {
            return trimCountyName;
        }
        return trimCountyName + trimDetailAddress;
    }

    private String trimToNull(String value) {
        String trimValue = StrUtil.trim(value);
        return StrUtil.isBlank(trimValue) ? null : trimValue;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            String trimValue = trimToNull(value);
            if (StrUtil.isNotBlank(trimValue)) {
                return trimValue;
            }
        }
        return null;
    }

}
