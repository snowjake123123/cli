package com.huake.erp.model.system.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 组织初始化默认仓库落库完成事件。
 *
 * <p>组织初始化建仓直接批量落库、不经仓库维护入口触发同步，由库存侧在
 * 初始化事务提交后消费本事件，批量补推 WMS 仓库快照。</p>
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Getter
@AllArgsConstructor
public class OrgWarehouseInitializedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 租户ID。
     */
    private final Long tenantId;
    /**
     * ERP组织ID。
     */
    private final Long orgId;
    /**
     * 本次初始化落库的仓库ID集合。
     */
    private final List<Long> warehouseIds;
}
