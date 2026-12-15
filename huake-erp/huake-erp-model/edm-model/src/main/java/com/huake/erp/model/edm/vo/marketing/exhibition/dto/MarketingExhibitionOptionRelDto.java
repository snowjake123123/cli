package com.huake.erp.model.edm.vo.marketing.exhibition.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会公共选项关系 DTO。
 *
 * @author 杨海生
 * @since 2026-07-08
 */
@Data
public class MarketingExhibitionOptionRelDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -3810655682289171650L;

    private Long exhibitionId;

    private Long optionId;

    private Integer optionType;

    private String optionName;
}
