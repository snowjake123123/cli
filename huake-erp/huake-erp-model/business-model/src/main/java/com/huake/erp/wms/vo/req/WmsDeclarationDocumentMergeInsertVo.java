package com.huake.erp.wms.vo.req;

import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 报关单证新增入参对象
 *
 * @author jiangzc
 * @since 2025-04-15
 */

@Getter
@Setter
@ToString
@ApiModel("报关单证新增入参对象")
public class WmsDeclarationDocumentMergeInsertVo implements Serializable {

    @ApiModelProperty("本次合并的子单id列表")
    private List<Long> needMergeDocumentIds;

    @ApiModelProperty("是否直接提交")
    private Boolean isSubmit;

    @ApiModelProperty("基本信息")
    private WmsDeclarationDocumentsBase base;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationOrderGenerateVo> products;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationOrderGenerateVo> mergedProducts;

    @ApiModelProperty(value = "费用信息")
    private BizCostManageVo orderCosts;

    @ApiModelProperty("交易信息")
    private WmsDeclarationDocumentsTrade trade;

    @ApiModelProperty("报关要素")
    private WmsDeclarationDocumentsElements elements;

    @ApiModelProperty("包装信息")
    private List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups;

    @ApiModelProperty("包装信息")
    private List<WmsDeclarationDocumentUpdateParcelGroup> mergedParcelGroups;

    @ApiModelProperty("单证要素")
    private List<WmsDeclarationDocumentPdSettingInfo> settings;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
