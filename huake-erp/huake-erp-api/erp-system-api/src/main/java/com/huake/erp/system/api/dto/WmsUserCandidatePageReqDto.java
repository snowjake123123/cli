package com.huake.erp.system.api.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * WMS 用户候选分页请求。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsUserCandidatePageReqDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orgId;
    private String keyword;
    private List<Long> userIds;
    /** WMS 漏斗已勾选置顶的用户 ID，仅参与排序，不缩小候选范围。 */
    private List<Long> pinnedUserIds;
    private Integer pageNum = 1;
    private Integer pageSize = 100;
}
