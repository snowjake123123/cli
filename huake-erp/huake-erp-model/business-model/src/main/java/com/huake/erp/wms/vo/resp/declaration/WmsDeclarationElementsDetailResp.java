package com.huake.erp.wms.vo.resp.declaration;

import com.huake.erp.wms.entity.WmsDeclarationElementsBase;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 查询申报详情反参
 *
 * @author jiangzc
 * @since 2023-06-05
 */

@Setter
@Getter
@ToString
@ApiModel("查询申报详情反参")
public class WmsDeclarationElementsDetailResp {

    @ApiModelProperty("基本信息")
    private WmsDeclarationElementsBase base;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationElementsProductResp> products;

    @ApiModelProperty("申报要素设置信息")
    private List<WmsDeclarationDocumentPdSettingInfo> pdSettings;

}
