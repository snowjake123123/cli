package com.huake.erp.wms.vo.resp.declaration;

import com.huake.erp.wms.entity.WmsDeclarationEntrustBase;
import com.huake.erp.wms.vo.resp.WmsBoxingOrderParcelResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 报关委托书详情反参
 *
 * @author jiangzc
 * @since 2023-06-03
 */

@Setter
@Getter
@ToString
@ApiModel("报关委托书详情反参")
public class WmsDeclarationEntrustDetailResp {

    @ApiModelProperty("基本信息")
    private WmsDeclarationEntrustBase base;

    @ApiModelProperty("包装信息")
    private List<WmsDeclarationEntrustProductResp> products;

    @ApiModelProperty("唛头信息")
    private List<WmsBoxingOrderParcelResp> parcels;


}
