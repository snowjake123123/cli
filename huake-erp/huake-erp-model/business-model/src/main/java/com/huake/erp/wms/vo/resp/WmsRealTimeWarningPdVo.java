package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-01-30
 */
@Getter
@Setter
public class WmsRealTimeWarningPdVo implements Serializable {

    @ApiModelProperty("商品ID")
    private Long pdId;

    @ApiModelProperty("仓库ID")
    private Long warehouseId;
}
