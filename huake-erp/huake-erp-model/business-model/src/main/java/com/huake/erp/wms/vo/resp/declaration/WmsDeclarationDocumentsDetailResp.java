package com.huake.erp.wms.vo.resp.declaration;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsDeclarationOrderGenerateVo;
import com.huake.erp.wms.vo.resp.WmsBoxingOrderDetailRespGroupBack;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 报关单证详情反参
 *
 * @author jiangzc
 * @since 2024-12-25
 */

@Setter
@Getter
@ToString
@ApiModel("报关单证详情反参")
public class WmsDeclarationDocumentsDetailResp extends WmsDeclarationContractPrintResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -5462958228726058240L;

    @ApiModelProperty("基本信息")
    private WmsDeclarationDocumentsBase base;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationOrderGenerateVo> products;

    @ApiModelProperty("合并后产品信息")
    private List<WmsDeclarationOrderGenerateVo> mergedProducts;

    @ApiModelProperty("费用信息")
    private List<BizCost> costs;

    @ApiModelProperty("交易信息")
    private WmsDeclarationDocumentsTradeResp trade;

    @ApiModelProperty("报关要素")
    private WmsDeclarationDocumentsElements elements;

    @ApiModelProperty("包装信息")
    private List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups;

    @ApiModelProperty("合并后包装信息")
    private List<WmsDeclarationDocumentUpdateParcelGroup> mergedParcelGroups;

    @ApiModelProperty("包装信息")
    private List<WmsBoxingOrderDetailRespGroupBack> parcels;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo mark;

    @ApiModelProperty("单证要素")
    private List<WmsDeclarationDocumentPdSettingInfo> settings;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty(value = "公共信息")
    private BaseFieldInfo baseFieldInfo;


    @Getter
    @Setter
    public static class BaseFieldInfo {

        //装箱单合计
        @ApiModelProperty("装箱单-数量合计")
        @NoFormatBigDecimal
        private BigDecimal packingNumCount = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-净重总计")
        @NoFormatBigDecimal
        private BigDecimal pdNetWeightCount = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-包装净重总计")
        @NoFormatBigDecimal
        private BigDecimal netWeightAmount = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-毛重总计")
        @NoFormatBigDecimal
        private BigDecimal grossWeightAmount = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-汇总产品净重合计")
        @NoFormatBigDecimal
        private BigDecimal pdNetWeightCountCollect = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-汇总包装净重合计")
        @NoFormatBigDecimal
        private BigDecimal netWeightAmountCollect = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-汇总包装毛重合计")
        @NoFormatBigDecimal
        private BigDecimal grossWeightAmountCollect = BigDecimal.ZERO;

        @ApiModelProperty("装箱单-汇总体积合计")
        @NoFormatBigDecimal
        private BigDecimal m3VolumeCountCollect;

        @ApiModelProperty("产品信息-产品金额合计")
        private BigDecimal totalAmount = BigDecimal.ZERO;

        @ApiModelProperty("费用信息-费用金额合计")
        private BigDecimal totalCostAmount = BigDecimal.ZERO;

        @ApiModelProperty("合计金额-产品金额 + 费用金额")
        private BigDecimal totalAlloyAmount = BigDecimal.ZERO;

        @ApiModelProperty(value = "贸易术语名称：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CRF 10:DIF")
        private String tradeTermName;

        @ApiModelProperty("结算方式")
        private String settlementMethodName;

        @ApiModelProperty(value = "结算方式英文名称")
        private String settlementMethodEnName;

        @ApiModelProperty("唛头描述")
        private String marksDescription;

        @ApiModelProperty("委托方")
        private String entrustingParty;

        @ApiModelProperty("货物名称")
        private String productStr;

        @ApiModelProperty("HS编码")
        private String hsCode;

        @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
        private String formCommerce;

        @ApiModelProperty("数/重量")
        private String productNumStr;

        @ApiModelProperty("包装情况")
        private String packageType;

        @ApiModelProperty("原产地")
        private String originPlace;

        @ApiModelProperty(value = "销售制单人id")
        private Long printSaleUserId;

        @ApiModelProperty(value = "银行帐号")
        private String bankAccount;

        @ApiModelProperty(value = "银行名称")
        private String bankName;

        @ApiModelProperty(value = "银行地址")
        private String bankAddress;
    }
}
