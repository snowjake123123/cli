package com.huake.erp.wms.vo.req;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 历史迁移对账差异分页查询入参。
 *
 * <p>仅传 ERP 迁移批次 ID；对账任务 ID、WMS 批次 ID 与管控身份由后端从批次受理报文解析填充。</p>
 *
 * @author kimi0614
 * @since 2026-09-10
 */
@Getter
@Setter
public class WmsMigrationReconcileDiffPageReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 迁移批次 ID（ERP 批次）。
     */
    @NotNull
    private Long batchId;

    /**
     * 页码，从 1 开始。
     */
    @NotNull
    private Long pageNum;

    /**
     * 每页条数。
     */
    @NotNull
    private Long pageSize;

    /**
     * 差异对象稳定键（可选过滤）。
     */
    private String reconcileKey;

    /**
     * 差异类型（可选过滤）。
     */
    private String differenceType;
}
