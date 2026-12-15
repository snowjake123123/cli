package com.huake.erp.business.vo.resp.cancel;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 订单作废审核流转vo
 *
 * @author xiaokang
 * @since 2024-11-16
 */
@Setter
@Getter
public class BizOrderCancelApprovalLimitVO {

    @ApiModelProperty("是否第一个拒绝")
    private boolean isFirstReject = false;

    @ApiModelProperty("是否最后一个同意")
    private boolean isLastAgree = false;

}


