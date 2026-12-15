package com.huake.erp.wms.vo.resp.declaration;

import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.wms.entity.WmsDeclarationContractTrade;
import com.huake.erp.wms.entity.WmsDeclarationOrderBase;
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
 * 报关单详情反参
 *
 * @author jiangzc
 * @since 2023-05-28
 */

@Setter
@Getter
@ToString
@ApiModel("报关单详情反参")
public class WmsDeclarationOrderDetailResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 7032413360959961320L;

    @ApiModelProperty("基本信息")
    private WmsDeclarationOrderBase base;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationOrderProductResp> products;

    @ApiModelProperty("包装信息")
    private List<WmsPackingUpdateParcelGroup> parcels;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo logistics;

    @ApiModelProperty("交易信息")
    private WmsDeclarationContractTrade trade;

}
