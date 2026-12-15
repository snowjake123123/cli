package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 订单简洁响应
 *
 * @author kimi
 * @since 2024-12-10
 **/
@Data
public class BizOrderRespVo {
    private Long orderId;
    private String orderCode;
    private Integer orderType;

    @ApiModelProperty("制单人")
    private Long preparedBy;
}
