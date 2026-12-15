package com.huake.erp.wms.vo.resp.declaration;

import com.alibaba.fastjson2.annotation.JSONField;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-02-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class WmsDeclarationContractPrintResp extends PrintModel {

    @Serial
    private static final long serialVersionUID = 7820474345728153644L;

    @ApiModelProperty("打印模板基础信息")
    private PrintBaseInfo baseInfo;

    @Getter
    @Setter
    public static class PrintBaseInfo {

        @ApiModelProperty("销售公司")
        private String orgName;

        @ApiModelProperty("销售公司地址")
        private String orgAddress;

        @ApiModelProperty("销售公司统一社会信用代码")
        private String orgBusinessLicense;

        @ApiModelProperty("单据编号")
        private String billCode;

        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("制单人")
        private String createName;

        @ApiModelProperty("制单人邮箱")
        private String createUserEmail;

        @ApiModelProperty("联系人")
        private String contactName;

        @ApiModelProperty("客户地址")
        private String customerAddress;

        @ApiModelProperty("联系电话")
        private String contactPhone;

        @ApiModelProperty("PO")
        private String po;

        @ApiModelProperty("运输方式名称")
        private String transportName;

        @ApiModelProperty("销售公司所在国家")
        private String orgCountry;

        @ApiModelProperty("销售公司所在城市")
        private String orgCity;

        @ApiModelProperty("装运港口")
        private String shipmentPort;

        @ApiModelProperty("交货时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date deliveryDate;

        @ApiModelProperty("原产地")
        private String originPlace;

        @ApiModelProperty("目的国")
        private String destinationCountry;

        @ApiModelProperty("结算方式")
        private String settlementMethodName;

        @ApiModelProperty("币别")
        private String currencyName;

        @ApiModelProperty("贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
        private String tradeTerm;

        @ApiModelProperty("支付属性")//出口订单-译文信息
        private String enDefinition;

        //费用信息
        @ApiModelProperty("快递运输费")
        private BigDecimal freight;

        @ApiModelProperty("数量总计")
        private BigDecimal sumProductCount;

        @ApiModelProperty("订单总金额")
        private BigDecimal orderTotalAmount;


        //银行信息
        @ApiModelProperty("账户名称")
        private String accountName;

        @ApiModelProperty(value = "银行账户")
        private String bankAccount;

        @ApiModelProperty(value = "swift码")
        private String swiftAccount;

        @ApiModelProperty(value = "银行名称")
        private String bankName;

        @ApiModelProperty(value = "银行地址")
        private String bankAddress;

        @ApiModelProperty(value = "单据日期")
        @JSONField(format = "yyyy-MM-dd")
        private Date orderTime;
    }
}
