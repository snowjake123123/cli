package com.huake.erp.user.internal.ai;

import lombok.Data;

import java.util.List;

/**
 * 按 ID 查公司（组织）的条件
 *
 * @author ai
 * @since 2026-11-24
 */
@Data
public class AiOrgQueryVo {

    /**
     * 公司（组织）ID，最多 500 个
     */
    private List<Long> orgIds;
}
