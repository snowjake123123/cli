package com.huake.erp.wms.vo.resp;

import com.alibaba.fastjson2.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 商业发票打印模板反参（英文模板反参）
 *
 * @author jiangzc
 * @since 2023-06-01
 */

@Setter
@Getter
@ApiModel("商业发票打印模板反参（英文模板反参）")
public class WmsCommercialInvoicePrintResp extends PrintModel {
    @Serial
    private static final long serialVersionUID = -3577347001958197698L;

    @ApiModelProperty("基本信息")
    private PrintBaseInfo baseInfo;

    @ApiModelProperty("产品信息")
    private List<PrintProductInfo> productInfos;

    @Getter
    @Setter
    public static class PrintBaseInfo {

        //本公司相关信息
        @ApiModelProperty("销售公司")
        private String orgName;

        @ApiModelProperty("销售公司地址")
        private String orgAddress;

        @ApiModelProperty("销售公司统一社会信用代码")
        private String orgBusinessLicense;

        @ApiModelProperty("制单人")
        private String createName;

        @ApiModelProperty("制单人电话")
        private String createUserPhone;

        @ApiModelProperty("制单人邮箱")
        private String createUserEmail;


        //客户相关信息
        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("客户地址")
        private String customerAddress;

        @ApiModelProperty("联系人")
        private String contactName;

        @ApiModelProperty("联系电话")
        private String contactPhone;

        @ApiModelProperty("客户联系人常用邮箱")
        private String contactEmail;


        //销售订单来源内容
        @ApiModelProperty("运输方式名称")
        private String transportName;

        @ApiModelProperty("销售订单-单据编号")
        private String sourceContractCode;

        @ApiModelProperty("销售订单-创建日期")
        @JSONField(format = "yyyy-MM-dd")
        private Date createTime;

        @ApiModelProperty("销售订单-贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
        private String tradeTerm;

        @ApiModelProperty("销售订单-信用证号")
        private String creditNumber;

        @ApiModelProperty("销售订单-结算方式")
        private String settlementMethodName;

        @ApiModelProperty("费用合计")
        private BigDecimal freight;

        @ApiModelProperty("订单总金额")
        private BigDecimal orderTotalAmount;

        @ApiModelProperty("币别")
        private String currencyName;

        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @JSONField(format = "yyyy-MM-dd")
        private Date billDate;

        @ApiModelProperty("单据编号")
        private String billCode;
    }

    @Getter
    @Setter
    public static class PrintProductInfo {
        @ApiModelProperty("产品名称")
        private String pdEnName;

        @ApiModelProperty("海关编码")
        private String customsCode;

        @ApiModelProperty("产品描述")
        private String pdDescription;

        @ApiModelProperty("订单数量")
        private BigDecimal orderNum;

        @ApiModelProperty("产品单价")
        private String unitPrice;

        @ApiModelProperty("产品金额")
        private String orderAmount;

        @ApiModelProperty("计量单位")
        private String meterUnitName;

        @ApiModelProperty("计量单位符号")
        private String meterUnitSymbol;

        @ApiModelProperty("币别")
        private String currencyName;
    }

}
