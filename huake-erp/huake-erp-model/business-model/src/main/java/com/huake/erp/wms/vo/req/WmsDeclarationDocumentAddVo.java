package com.huake.erp.wms.vo.req;

import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-08
 */
@Getter
@Setter
@ApiModel("报关单证新增参数")
public class WmsDeclarationDocumentAddVo implements Serializable {

    @ApiModelProperty("基本信息")
    private WmsDeclarationDocumentAddBaseVo baseVo;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationDocumentsProduct> products;

    @ApiModelProperty("合并产品信息")
    private List<WmsDeclarationDocumentsProduct> mergedProducts;

    @ApiModelProperty(value = "费用信息")
    private BizCostManageVo orderCosts;

    @ApiModelProperty("交易信息")
    private WmsDeclarationDocumentsTrade trade;

    @ApiModelProperty("报关要素")
    private WmsDeclarationDocumentsElements elements;

    @ApiModelProperty("包装信息")
    private List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups;

    @ApiModelProperty("合并产品的包装信息")
    private List<WmsDeclarationDocumentUpdateParcelGroup> mergedParcelGroups;

    @ApiModelProperty("单证要素")
    private List<WmsDeclarationDocumentPdSettingInfo> settings;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}
