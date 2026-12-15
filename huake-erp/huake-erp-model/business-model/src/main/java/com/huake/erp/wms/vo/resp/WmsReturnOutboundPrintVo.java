package com.huake.erp.wms.vo.resp;

import com.alibaba.fastjson2.annotation.JSONField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 退货出库单
 *
 * @author lwk
 * @since 2025-10-18
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "WmsReturnOutboundPrintVo", description = "WmsReturnOutboundPrintVo打印对象")
public class WmsReturnOutboundPrintVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = 7603053081096171879L;

    @ApiModelProperty("基本信息")
    private PrintBaseInfo base;

    @ApiModelProperty("产品信息")
    private List<PrintProductInfo> products;

    @Getter
    @Setter
    public static class PrintBaseInfo {
        @ApiModelProperty("单据编号")
        private String billCode;

        @ApiModelProperty(value = "单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date billDate;

        @ApiModelProperty("源单编号")
        private String sourceOrderCode;

        @ApiModelProperty(value = "源单类型：42采购退货单,43生产退货单,委外退货")
        private String sourceOrderTypeName;

        @ApiModelProperty("供货商名称")
        private String supplierName;

        @ApiModelProperty("业务类型名称")
        private String businessTypeName;

        @ApiModelProperty("销售订单编号")
        private String saleCode;

        @ApiModelProperty(value = "销售源制单人名称")
        private String saleCreateName;

        @ApiModelProperty("制单人")
        private String preparedName;

        @ApiModelProperty(value = "协作人")
        private String cooperationName;

        @ApiModelProperty("创建人")
        private String createName;

        @ApiModelProperty("创建时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date createTime;

        @ApiModelProperty("备注")
        private String remark;
    }

    @Getter
    @Setter
    public static class PrintProductInfo {

        @ApiModelProperty("产品编码")
        private String pdCode;

        @ApiModelProperty("产品名称")
        private String pdCnName;
        /**
         * 产品型号中文
         */
        @ApiModelProperty("产品型号中文")
        private String pdCnModel;

        @ApiModelProperty("产品中文规格")
        private String specsCnName;
        /**
         * 订单数量
         */
        @ApiModelProperty("订单数量")
        @NoFormatBigDecimal
        private BigDecimal orderNum;

        @ApiModelProperty(value = "退货数量")
        @NoFormatBigDecimal
        private BigDecimal returnNum;

        @ApiModelProperty(value = "退货原因")
        private String returnReason;

        @ApiModelProperty("单位")
        private String meterUnitName;

        @ApiModelProperty(value = "备注")
        private String remark;

    }
}
