package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 入库仓位、批次和效期开关及产品保质期查询结果。
 *
 * @author 杨海生
 * @since 2026-08-31
 */
@Getter
@Setter
@ApiModel(value = "WmsEntryManagementSwitchRespVo", description = "入库仓位、批次和效期开关及产品保质期查询结果")
public class WmsEntryManagementSwitchRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否启用仓位管理，未传仓库 ID 时为空。
     */
    @ApiModelProperty(value = "是否启用仓位管理，未传仓库 ID 时为空")
    private Boolean positionManagementEnabled;

    /**
     * 当前组织是否启用批次管理。
     */
    @ApiModelProperty(value = "当前组织是否启用批次管理")
    private Boolean batchEnabled;

    /**
     * 产品是否启用效期管理，未传 SPU 产品 ID 时为空。
     */
    @ApiModelProperty(value = "产品是否启用效期管理，未传 SPU 产品 ID 时为空")
    private Boolean expiryEnabled;

    /**
     * 产品保质期数值，未传 SPU 产品 ID 或库存设置缺失时为空。
     */
    @ApiModelProperty(value = "产品保质期数值，未传 SPU 产品 ID 或库存设置缺失时为空")
    private Integer sellByDate;

    /**
     * 产品保质期计量单位，未传 SPU 产品 ID 或库存设置缺失时为空。
     */
    @ApiModelProperty(value = "产品保质期计量单位，未传 SPU 产品 ID 或库存设置缺失时为空")
    private String sellDateUnit;
}
