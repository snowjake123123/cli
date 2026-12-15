package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 付款单分页列表响应
 *
 * @author kimi
 * @since 2024-10-12
 **/
@Getter
@Setter
@ToString
@ApiModel("付款单分页列表响应")
public class FmsPaymentBillListVo extends FmsPaymentBillPageVo {
    @Serial
    private static final long serialVersionUID = -4406972873715761631L;

    @ApiModelProperty("子单集合")
    private List<FmsPaymentBillPageVo> subList;
}
