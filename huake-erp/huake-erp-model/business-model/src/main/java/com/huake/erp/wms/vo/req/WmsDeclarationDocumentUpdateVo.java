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
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 报关单证修改入参对象
 *
 * @author jiangzc
 * @since 2024-12-26
 */

@Getter
@Setter
@ToString
@ApiModel("报关单证修改入参对象")
public class WmsDeclarationDocumentUpdateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1850148658858039766L;

    @ApiModelProperty("基础信息")
    private WmsDeclarationDocumentsBaseUpdateVo base;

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
