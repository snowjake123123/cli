package com.huake.erp.business.vo.req;

import com.huake.erp.business.vo.resp.BizInventoryReminderOrderPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 订单批量修改入库提醒单协作人
 *
 * @author kimi
 * @since 2025-06-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizInventoryReminderOrderBatchEditReqVo", description = "订单批量修改入库提醒单协作人")
public class BizInventoryReminderOrderBatchEditReqVo {
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;

    @ApiModelProperty(value = "单据id")
    private List<Long> orderIds;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty(value = "批量修改范围参数")
    private BizInventoryReminderOrderPageReqVo reqVo;
}
