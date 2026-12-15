package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

/**
 * 补修明细数据库分页请求。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修明细分页")
public class InventoryRepairItemsPageReqVo {
    /**
     * 补修任务。
     */
    private Long taskId;

    /**
     * 可选结果状态。
     */
    private Integer status;

    /**
     * 页码，从 1 开始。
     */
    private Integer pageNum;

    /**
     * 每页数量，1 至 200。
     */
    private Integer pageSize;

}
