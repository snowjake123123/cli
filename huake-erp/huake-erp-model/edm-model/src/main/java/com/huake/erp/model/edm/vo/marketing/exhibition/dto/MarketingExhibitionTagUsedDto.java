package com.huake.erp.model.edm.vo.marketing.exhibition.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会标签使用统计 DTO。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
public class MarketingExhibitionTagUsedDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 2440428607003199926L;

    private Long tagId;

    private String tagName;

    private Long usedCount;
}
