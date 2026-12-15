package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2025-12-29
 */
@Getter
@Setter
public class FmsOtherReceiptSubmitRespVo {

    @ApiModelProperty("单据ID")
    private Long id;

    @ApiModelProperty("是否允许提交")
    private Boolean isSupportSubmit;

    @ApiModelProperty("已关闭 单据")
    private String closedOrderStr;

    @ApiModelProperty("已作废 单据")
    private String cancelledOrderStr;


}
