package com.huake.erp.model.system.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 地理区域名称匹配结果
 *
 * @author 杨海生
 * @since 2026-07-06
 */
@Getter
@Setter
@ToString
public class SysGeographicalMatchDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 6616536026997774962L;

    private Long regionId;

    private String regionName;

    private Long countryId;

    private String countryName;

    private Long provinceId;

    private String provinceName;

    private Long cityId;

    private String cityName;
}
