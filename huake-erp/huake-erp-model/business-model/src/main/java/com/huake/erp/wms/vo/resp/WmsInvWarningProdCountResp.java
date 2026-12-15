package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存预警产品数量统计指标响应
 * @author lwk
 * @since 2026-01-19 14:05:05
 */
@Getter
@Setter
@ApiModel(value = "WmsInvWarningProdCountResp", description = "库存预警产品数量统计指标响应")
public class WmsInvWarningProdCountResp implements Serializable {
    @Serial
    private static final long serialVersionUID = -165777740260452373L;
    
    @ApiModelProperty("警告超量库存数")
    private Integer warningOverstockCount;

    @ApiModelProperty("警告不足库存数")
    private Integer warningShortageCount;

    @ApiModelProperty("紧急超量库存数")
    private Integer urgentOverstockCount;

    @ApiModelProperty("紧急不足库存数")
    private Integer urgentShortageCount;

    @ApiModelProperty("普通超量库存数")
    private Integer normalOverstockCount;

    @ApiModelProperty("普通不足库存数")
    private Integer normalShortageCount;

}
