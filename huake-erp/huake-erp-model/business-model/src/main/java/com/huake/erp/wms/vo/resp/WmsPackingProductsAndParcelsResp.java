package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-05-08
 */
@Getter
@Setter
@ToString
@ApiModel("拣配包装单相关包裹信息返回参数")
public class WmsPackingProductsAndParcelsResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 7375520047599630047L;

    @ApiModelProperty("拣配包装单相关产品信息反参")
    private List<WmsPackingProductResp> products;

    @ApiModelProperty("拣配包装单包裹信息表")
    private List<WmsPackingUpdateParcelGroup> parcels;
}
