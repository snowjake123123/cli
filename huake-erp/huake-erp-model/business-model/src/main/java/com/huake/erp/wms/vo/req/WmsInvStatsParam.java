package com.huake.erp.wms.vo.req;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 库存统计参数
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Data
public class WmsInvStatsParam implements Serializable {
    @Serial
    private static final long serialVersionUID = 8751101910642526436L;

    /**
     * 产品ID
     */
    private Long pdId;
    private Long skuPdId;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 仓位ID
     */
    private List<Long> positionId = new ArrayList<>();

    /**
     * 组织ID
     */
    private Long orgId;

    /**
     * 是否包含过期库存；调拨/其他出库详情回显与校验声明 true（过期批次可出，可用量不剔除过期），
     * 其余调用方缺省不包含——按组织禁止过期库存参数口径。
     */
    private Boolean includeExpiredInventory;
}
