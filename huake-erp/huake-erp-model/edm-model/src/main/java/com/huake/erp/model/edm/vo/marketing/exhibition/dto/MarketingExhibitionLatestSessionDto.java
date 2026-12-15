package com.huake.erp.model.edm.vo.marketing.exhibition.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 展会最新届次聚合 DTO。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
public class MarketingExhibitionLatestSessionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 8568516833248953351L;

    private Long exhibitionId;

    private Long sessionId;

    private String sessionName;

    private Date startTime;

    private Date endTime;
}
