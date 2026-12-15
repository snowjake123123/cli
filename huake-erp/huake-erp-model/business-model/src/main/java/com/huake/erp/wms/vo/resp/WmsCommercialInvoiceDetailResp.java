package com.huake.erp.wms.vo.resp;

import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.wms.entity.WmsCommercialInvoiceBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 商业发票详情反参
 *
 * @author jiangzc
 * @since 2023-06-01
 */

@Setter
@Getter
@ToString
@ApiModel("商业发票详情反参")
public class WmsCommercialInvoiceDetailResp {
    @ApiModelProperty("基本信息")
    private WmsCommercialInvoiceBase base;

    @ApiModelProperty("产品信息")
    private List<WmsCommercialInvoiceProductResp> products;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo logistics;


}
