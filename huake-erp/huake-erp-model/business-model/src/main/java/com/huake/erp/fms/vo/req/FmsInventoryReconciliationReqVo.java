package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 库存对账结果查询条件。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@ApiModel("库存对账结果查询条件")
public class FmsInventoryReconciliationReqVo extends PageVO {
    /**
     * READY 库存对账构建 ID。
     */
    @ApiModelProperty(value = "构建 ID", required = true)
    private Long buildId;
    /**
     * 可选的开始日期一致性校验。
     */
    @ApiModelProperty("开始日期")
    private LocalDate startTime;
    /**
     * 可选的结束日期一致性校验。
     */
    @ApiModelProperty("结束日期")
    private LocalDate endTime;
    /**
     * 期初库存过滤：0 全部，1 为零，2 不为零。
     */
    @ApiModelProperty("期初库存: 0全部 1为零 2不为零")
    private Integer beginInventory = 0;
    /**
     * 本期入库过滤：0 全部，1 为零，2 不为零。
     */
    @ApiModelProperty("本期入库: 0全部 1为零 2不为零")
    private Integer inInventory = 0;
    /**
     * 本期出库过滤：0 全部，1 为零，2 不为零。
     */
    @ApiModelProperty("本期出库: 0全部 1为零 2不为零")
    private Integer outInventory = 0;
    /**
     * 期末库存过滤：0 全部，1 为零，2 不为零。
     */
    @ApiModelProperty("期末库存: 0全部 1为零 2不为零")
    private Integer endInventory = 0;
}
