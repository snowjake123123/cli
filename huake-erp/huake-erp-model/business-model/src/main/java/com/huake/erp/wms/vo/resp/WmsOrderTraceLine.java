package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-11-01
 */
@Data
@ApiModel(value = "WmsOrderTraceLine", description = "关联订单-全景数据-关系数据")
public class WmsOrderTraceLine implements Serializable {

    @Serial
    private static final long serialVersionUID = -8154150391596871868L;

    @ApiModelProperty(value = "源ID")
    private Long from;

    @ApiModelProperty(value = "目标ID")
    private Long to;
}
