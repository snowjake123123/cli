package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 库存调拨出库单产品仓库仓位设置入参 VO
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferOutProductDetailVo", description = "库存调拨出库单产品仓库仓位设置入参 VO")
public class WmsTransferOutProductDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6197749196186220545L;

    @ApiModelProperty("产品仓库仓位调拨数量")
    private @Valid List<WmsTransferOutProductDetail> transferOutProductDetails;


}

