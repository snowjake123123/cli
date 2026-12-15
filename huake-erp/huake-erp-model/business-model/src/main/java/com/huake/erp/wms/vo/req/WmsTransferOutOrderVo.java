package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.entity.WmsTransferOutProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.util.List;

/**
 * 库存调拨出库单新增or编辑入参 VO
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferOutOrderVo", description = "库存调拨出库单新增or编辑入参 VO")
public class WmsTransferOutOrderVo extends WmsTransferOutOrder {

    @Serial
    private static final long serialVersionUID = -6197749196186220545L;

    @ApiModelProperty(value = "产品信息")
    @NotEmpty(message = "产品信息不能为空")
    private @Valid List<WmsTransferOutProduct> products;

}

