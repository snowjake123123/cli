package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 迁移专项成本层修复结果。
 *
 * @author kimi0614
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("迁移专项成本层修复结果")
public class SpecialCostLayerRepairRespVo {

    /**
     * 专项归属总数。
     */
    @ApiModelProperty("专项归属总数")
    private Integer ownershipTotal;

    /**
     * 是否异步执行:true=任务已提交后台分批执行,进度查看服务日志。
     */
    @ApiModelProperty("true=任务已提交后台分批执行")
    private Boolean async;

    /**
     * 执行说明。
     */
    @ApiModelProperty("执行说明")
    private String message;

    /**
     * 本次修复（拆分补建）的归属数。
     */
    @ApiModelProperty("本次修复的归属数")
    private Integer repairedCount;

    /**
     * 幂等跳过的归属数。
     */
    @ApiModelProperty("幂等跳过的归属数")
    private Integer skippedCount;

    /**
     * 公共层余量不足、未足额修复的归属键（SKU:批次:原因）。
     */
    @ApiModelProperty("公共层余量不足的归属键")
    private List<String> insufficientKeys;
}
