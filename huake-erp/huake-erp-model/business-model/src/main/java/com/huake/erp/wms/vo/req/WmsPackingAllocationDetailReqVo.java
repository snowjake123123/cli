package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 拣配包装手工分配详情请求。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配详情请求")
public class WmsPackingAllocationDetailReqVo {

    @NotNull
    @ApiModelProperty(value = "拣配包装单 ID", required = true)
    private Long packingId;

    @NotNull
    @ApiModelProperty(value = "拣配包装产品行 ID", required = true)
    private Long packingProductId;
}
