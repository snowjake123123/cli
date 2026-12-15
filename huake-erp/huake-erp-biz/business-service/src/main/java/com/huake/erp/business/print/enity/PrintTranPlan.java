package com.huake.erp.business.print.enity;

import com.huake.erp.business.entity.BizOrderTransPlan;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 运输方案
 *
 * @author kimi
 * @since 2024-10-28
 **/
@Data
public class PrintTranPlan {
    @ApiModelProperty("运输方案-客户地址")
    private BizOrderTransPlan customerAddress;
}
