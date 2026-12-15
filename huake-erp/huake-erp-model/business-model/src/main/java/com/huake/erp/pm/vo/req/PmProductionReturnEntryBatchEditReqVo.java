package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 订单批量修改退料入库单协作人
 *
 * @author kimi
 * @since 2025-06-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PmProductionReturnEntryBatchEditReqVo", description = "订单批量修改退料入库单协作人")
public class PmProductionReturnEntryBatchEditReqVo {
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    @NotNull(message = "{NotNull.PmProductionReturnEntryBatchEditReqVo.cooperationBy}")
    private Long cooperationBy;

    @ApiModelProperty(value = "单据id")
    private List<Long> orderIds;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    @NotNull(message = "{NotNull.PmProductionReturnEntryBatchEditReqVo.editType}")
    private Integer editType;

    @ApiModelProperty(value = "批量修改范围参数")
    private PmProductionReturnEntryReqVo reqVo;
}
