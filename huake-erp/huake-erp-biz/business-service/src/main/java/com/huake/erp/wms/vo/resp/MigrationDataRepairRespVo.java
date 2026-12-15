package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.api.dto.migration.EcommerceAnchorRepairRespDto;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 迁移错位数据修复结果（电商占用行锚 + 专项成本缺口两段汇总回执）。
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@Getter
@Setter
@ApiModel(value = "MigrationDataRepairRespVo", description = "迁移错位数据修复结果")
public class MigrationDataRepairRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否演练模式（演练只统计不落任何更新，专项成本段不受理）。
     */
    @ApiModelProperty(value = "是否演练模式")
    private Boolean dryRun;

    /**
     * 段一回执：电商占用/分配行锚修正（跨租户全量）。
     */
    @ApiModelProperty(value = "电商占用行锚修正回执")
    private EcommerceAnchorRepairRespDto ecommerceAnchorRepair;

    /**
     * 段二回执：专项成本缺口修复（跨租户，异步受理）。
     */
    @ApiModelProperty(value = "专项成本缺口修复回执")
    private SpecialCostLayerRepairRespVo specialCostGapRepair;

    /**
     * 汇总说明。
     */
    @ApiModelProperty(value = "汇总说明")
    private String message;
}
