package com.huake.erp.wms.vo.resp.declaration;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-02-29
 */
@Getter
@Setter
public class WmsDeclarationOrderPrintResp extends PrintModel {


    @Serial
    private static final long serialVersionUID = -1127590519251623935L;

    @ApiModelProperty("打印模板基础信息")
    private PrintBaseInfo baseInfo;

    @ApiModelProperty("产品信息")
    private List<PrintProductInfo> productInfos;


    @Getter
    @Setter
    public static class PrintBaseInfo {

        @ApiModelProperty("经营单位")
        private String orgName;

        @ApiModelProperty("运输方式名称")
        private String transportName;

        @ApiModelProperty("提运单号")
        private String waybillNumber;

        @ApiModelProperty("贸易方式")
        private String tradePattern;

        @ApiModelProperty("征免性质")
        private String exemptionNature;

        @ApiModelProperty("境外提货人")
        private String customerName;

        @ApiModelProperty("许可证号")
        private String licenseNumber;

        @ApiModelProperty("贸易国（地区）")
        private String tradingNation;

        @ApiModelProperty("运抵国（地区）")
        private String shipment;

        @ApiModelProperty("指运港")
        private String destinationPort;

        @ApiModelProperty("境内货源地")
        private String domestiSources = StrUtil.EMPTY;

        @ApiModelProperty("成交方式")
        private String saleMode;

        @ApiModelProperty("运费")
        private BigDecimal freight;

        @ApiModelProperty("保费")
        private BigDecimal premiums;

        @ApiModelProperty("杂费")
        private BigDecimal incidentals;

        @ApiModelProperty("包装种类")
        private String packagingType;

        @ApiModelProperty("件数")
        private String itemCount;

        @ApiModelProperty("合同协议号")
        private String billCode;

        @ApiModelProperty("毛重")
        private BigDecimal grossWeight;

        @ApiModelProperty("净重")
        private BigDecimal netWeight;

        @ApiModelProperty("备注")
        private String remark;


        @ApiModelProperty("境内发货人/生产销售单位")
        private String domesticConsignors;

        @ApiModelProperty("备案号")
        private String fileNumber;

        @ApiModelProperty("贸易术语")
        private String tradeTermName;

        @ApiModelProperty("随附单证及编号")
        private String attachedDocuments;
        /**
         * 海关备案号
         */
        @ApiModelProperty("海关备案号")
        private String customsRecordNumber;
    }


    @Getter
    @Setter
    public static class PrintProductInfo {
        @ApiModelProperty("海关编码")
        private String customsCode;

        @ApiModelProperty("产品名称")
        private String pdCnName;

        @ApiModelProperty("规则型号")
        private String ruleModel;

        @ApiModelProperty("数量及单位")
        private String orderNum;

        @ApiModelProperty("原产国")
        private String originCountry = "中国";

        @ApiModelProperty("最终目的国")
        private String destinationCountry;

        @ApiModelProperty("单价")
        private BigDecimal unitPrice;

        @ApiModelProperty("总价")
        private BigDecimal orderAmount;

        @ApiModelProperty("币别")
        private String currencyName;

        @ApiModelProperty("境内货源地")
        private String goodsSource;

        @ApiModelProperty("征免方式")
        private String taxExemptionMethod;
    }

}
