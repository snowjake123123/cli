package com.huake.erp.system.api.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * WMS 用户候选批量解析请求。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsUserCandidateResolveReqDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orgId;
    private String keyword;
    private List<Long> userIds;
    private Integer limit = 10000;
}
