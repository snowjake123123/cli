package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 入库仓位、批次和效期开关查询入参。
 *
 * @author 杨海生
 * @since 2026-08-31
 */
@Getter
@Setter
@ApiModel(value = "WmsEntryManagementSwitchReqVo", description = "入库仓位、批次和效期开关查询入参")
public class WmsEntryManagementSwitchReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID，未传时不查询仓位管理开关。
     */
    @ApiModelProperty(value = "仓库 ID，未传时不查询仓位管理开关")
    private Long warehouseId;

    /**
     * SPU 产品 ID，未传时不查询效期管理开关。
     */
    @ApiModelProperty(value = "SPU 产品 ID，未传时不查询效期管理开关")
    private Long pdId;
}
