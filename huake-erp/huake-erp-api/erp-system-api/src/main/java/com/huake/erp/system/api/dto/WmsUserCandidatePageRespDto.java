package com.huake.erp.system.api.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * WMS 用户候选分页响应。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsUserCandidatePageRespDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<WmsUserCandidateDto> records;
    private long total;
    private long pageNum;
    private long pageSize;
}
