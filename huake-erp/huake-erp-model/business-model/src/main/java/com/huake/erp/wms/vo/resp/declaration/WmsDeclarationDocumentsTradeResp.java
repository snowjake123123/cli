package com.huake.erp.wms.vo.resp.declaration;

import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author rex
 * @since 2025-01-15
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(description = "报关单证 - 交易信息Resp ")
public class WmsDeclarationDocumentsTradeResp extends WmsDeclarationDocumentsTrade {

    @ApiModelProperty(value = "运输方式名称")
    private String transportNameEn;

    @ApiModelProperty(value = "装运港口")
    private String shipmentPortEn;

    @ApiModelProperty(value = "目的港口")
    private String destinationPortEn;

    @ApiModelProperty(value = "目的国家")
    private String destinationCountryEn;
}
