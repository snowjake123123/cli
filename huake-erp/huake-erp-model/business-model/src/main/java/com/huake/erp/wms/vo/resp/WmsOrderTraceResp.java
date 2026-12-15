package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-11-01
 */
@Data
@ApiModel(value = "WmsOrderTraceResp", description = "关联订单-全景数据")
public class WmsOrderTraceResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1853659001104235497L;

    @ApiModelProperty(value = "节点数据")
    private List<WmsOrderTraceNode> nodeList;

    @ApiModelProperty(value = "关系数据")
    private List<WmsOrderTraceLine> lineList;
}
