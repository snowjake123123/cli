package com.huake.erp.wms.vo.resp;

import com.alibaba.fastjson2.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-02-29
 */
@Getter
@Setter
public class WmsBoxingOrderPrintResp extends PrintModel {

    @Serial
    private static final long serialVersionUID = 7820474345728153644L;

    @ApiModelProperty("打印模板基础信息")
    private PrintBaseInfo baseInfo;

    @ApiModelProperty("包装信息")
    private List<PrintPackageInfo> parcelPds;


    @Getter
    @Setter
    public static class PrintBaseInfo {

        @ApiModelProperty("公司管理-英文名称")
        private String orgName;

        @ApiModelProperty("公司管理-英文地址")
        private String orgAddress;

        @ApiModelProperty("制单人")
        private String createName;

        @ApiModelProperty("制单人工作电话")
        private String createPhone;

        @ApiModelProperty("制单人邮箱")
        private String createUserEmail;


        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("客户地址")
        private String customerAddress;

        @ApiModelProperty("联系人")
        private String contactName;

        @ApiModelProperty("联系电话")
        private String contactPhone;

        @ApiModelProperty("联系邮箱")
        private String contactEmail;


        @ApiModelProperty("运输方式名称")
        private String transportName;


        @ApiModelProperty("单据编号")
        private String billCode;

        @ApiModelProperty("商业发票单据编号")
        private String invoiceBillCode;

        @ApiModelProperty("合同编号")
        private String sourceContractCode;

        @ApiModelProperty("单据编号-创建时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date billCreateDate;

        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @JSONField(format = "yyyy-MM-dd")
        private Date billDate;

        @ApiModelProperty("商业发票单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @JSONField(format = "yyyy-MM-dd")
        private Date invoiceBillDate;

        @ApiModelProperty("交货时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date deliveryDate;

        @ApiModelProperty("信用证号")
        private String creditNumber;

        @ApiModelProperty("支付方式")
        private String paymentMethodName;


        //费用信息
        @ApiModelProperty("数量合计")
        private BigDecimal totalQuantity;

        @ApiModelProperty("净重总计")
        private BigDecimal totalNetWeight;

        @ApiModelProperty("毛重总计")
        private BigDecimal totalGrossWeight;

        @ApiModelProperty("装运港口")
        private String shipmentPort;

        @ApiModelProperty("目的港口")
        private String destinationPort;

    }


    @Getter
    @Setter
    public static class PrintPackageInfo {

        @ApiModelProperty("唛头描述")
        private String marksDescription;

        @ApiModelProperty("包裹id")
        private Long parcelId;

        @ApiModelProperty("产品名称")
        private String pdEnName;

        @ApiModelProperty("产品规格")
        private String pdEnModel;

        @ApiModelProperty("海关编码")
        private String customsCode;

        @ApiModelProperty("包装方式")
        private String parcelStyle;

        @ApiModelProperty("数量")
        private BigDecimal packingNum;

        @ApiModelProperty("包装单位")
        private String parcelUnitName;

        /**
         * 长
         */
        @ApiModelProperty("长")
        @NoFormatBigDecimal
        private BigDecimal length;
        /**
         * 宽
         */
        @ApiModelProperty("宽")
        @NoFormatBigDecimal
        private BigDecimal width;
        /**
         * 高
         */
        @ApiModelProperty("高")
        @NoFormatBigDecimal
        private BigDecimal height;
        /**
         * 净重
         */
        @ApiModelProperty("净重")
        @NoFormatBigDecimal
        private BigDecimal pdNetWeight;
        /**
         * 毛重
         */
        @ApiModelProperty("毛重")
        @NoFormatBigDecimal
        private BigDecimal grossWeight;

        @ApiModelProperty("计量单位")
        private String meterUnitName;

        @ApiModelProperty("计量单位符号")
        private String meterUnitSymbol;
    }

}
