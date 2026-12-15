package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 库存对账构建状态响应。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@ApiModel("库存对账构建状态")
public class FmsInventoryReconciliationBuildRespVo implements Serializable {
    /**
     * 库存对账构建 ID。
     */
    @ApiModelProperty("构建 ID")
    private Long buildId;
    /**
     * 构建状态：0 BUILDING，1 READY，2 FAILED，3 EXPIRED。
     */
    @ApiModelProperty("构建状态: 0 BUILDING 1 READY 2 FAILED 3 EXPIRED")
    private Integer status;
    /**
     * prepare 是否复用已有活动构建。
     */
    @ApiModelProperty("是否复用已有构建")
    private Boolean reused;
    /**
     * 构建阶段：0 PREPARE，1 WMS_FACT，2 MASTER_DATA，3 COST，4 VALIDATE，5 COMPLETE。
     */
    @ApiModelProperty("构建阶段")
    private Integer stage;
    /**
     * 已拉取并写入的 WMS 维度行数。
     */
    @ApiModelProperty("已处理行数")
    private Long processedCount;
    /**
     * READY 结果总行数。
     */
    @ApiModelProperty("结果总行数")
    private Long rowCount;
    /**
     * READY 结果过期时间。
     */
    @ApiModelProperty("过期时间")
    private LocalDateTime expireAt;
    /**
     * 构建失败时的稳定错误码。
     */
    @ApiModelProperty("稳定错误码")
    private String errorCode;
}
