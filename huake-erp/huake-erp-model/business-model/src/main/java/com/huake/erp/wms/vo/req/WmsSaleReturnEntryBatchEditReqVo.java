package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 订单批量修改协作人
 *
 * @author kimi
 * @since 2025-06-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PmOutsourcingEntryBatchEditReqVo", description = "订单批量修改协作人")
public class WmsSaleReturnEntryBatchEditReqVo {
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;
    
    @ApiModelProperty(value = "单据id")
    @NotEmpty(message = "单据id不能为空")
    private List<Long> orderIds;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;
    
    @ApiModelProperty(value = "批量修改范围参数")
    private WmsSaleReturnEntryReqVo reqVo;
}
