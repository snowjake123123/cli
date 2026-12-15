package com.huake.erp.user.internal.ai;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 企业名单分页 { total, list }
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiTenantPageVo {

    /**
     * 总数
     */
    private long total;

    /**
     * 当前页
     */
    private List<AiTenantBriefVo> list;
}
