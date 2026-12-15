package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 订单批量修改工厂发货单协作人
 *
 * @author kimi
 * @since 2025-06-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizFactoryInvoiceBatchEditReqVo", description = "订单批量修改工厂发货单协作人")
public class BizFactoryInvoiceBatchEditReqVo {
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;

    @ApiModelProperty(value = "单据id")
    @NotEmpty(message = "{NotEmpty.BizFactoryInvoiceBatchEditReqVo.orderIds}")
    private List<Long> orderIds;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty(value = "批量修改范围参数")
    private BizFactoryInvoiceOrderPageReqVo reqVo;
}
