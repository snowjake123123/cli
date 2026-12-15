package com.huake.erp.wms.vo.resp;

import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 拣配包装单详情反参
 *
 * @author jiangzc
 * @since 2023-05-04
 */

@Setter
@Getter
@ToString
@ApiModel("拣配包装单详情反参")
public class WmsPackingDetailResp extends PrintModel {

    @ApiModelProperty("基本信息")
    private WmsPackingBase packingBase;

    @ApiModelProperty("包装信息")
    private List<WmsPackingProductResp> products;

    @ApiModelProperty("包裹信息列表")
    private List<WmsPackingUpdateParcelGroup> parcels;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo logistics;

}
