package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsTransferInProductDetail;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 库存调拨入库单产品仓库仓位设置入参 VO
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInProductDetailVo", description = "库存调拨入库单产品仓库仓位设置入参 VO")
public class WmsTransferInProductDetailVo implements Serializable {

    private static final long serialVersionUID = -6197749196186220545L;

    @ApiModelProperty("产品仓库仓位调拨数量")
    private List<WmsTransferInProductDetail> productDetails;


}

