package com.huake.erp.user.internal.ai;

import lombok.Data;

import java.util.List;

/**
 * jh-ai 分页读取企业名单
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
public class AiTenantPageReqVo {

    /**
     * 企业名称或编码，模糊匹配，可空
     */
    private String keyword;

    /**
     * 指定企业 ID，可空；给了就只查这些
     */
    private List<Long> tenantIds;

    /**
     * 只查状态：1 正常、0 停用或过期；可空表示全部
     */
    private Integer status;

    /**
     * 页码，从 1 开始
     */
    private long pageNum = 1;

    /**
     * 每页条数，最大 500
     */
    private long pageSize = 50;
}
