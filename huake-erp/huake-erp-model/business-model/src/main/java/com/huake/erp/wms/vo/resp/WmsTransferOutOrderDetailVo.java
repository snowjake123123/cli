package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsTransferOutOrder;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 库存调拨出库单详情
 *
 * @author kimi
 * @since 2025-09-19
 **/

@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferOutOrderDetailVo")
public class WmsTransferOutOrderDetailVo {

    @Serial
    private static final long serialVersionUID = -6197749196186220545L;
    
    @ApiModelProperty(value = "基础信息")
    private WmsTransferOutOrder base;

    @ApiModelProperty(value = "产品信息")
    private List<WmsTransferOutProductVo> products;

}

