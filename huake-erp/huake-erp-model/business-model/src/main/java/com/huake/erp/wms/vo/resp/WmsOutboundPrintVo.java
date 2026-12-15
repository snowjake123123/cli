package com.huake.erp.wms.vo.resp;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 出库单
 *
 * @author kimi
 * @since 2024-06-12
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "WmsOutboundPrintVo", description = "WmsOutboundPrintVo")
public class WmsOutboundPrintVo extends PrintModel {
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("基本信息")
    private PrintBaseInfo base;

    @ApiModelProperty("产品信息")
    private List<PrintProductInfo> products;

    @Getter
    @Setter
    public static class PrintBaseInfo {
        @ApiModelProperty("制单人")
        private String createName;

        @ApiModelProperty("单据编号")
        private String billCode;
        @ApiModelProperty("源单编号")
        private String sourceBillCode;
        @ApiModelProperty("单据编号-创建时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date billDate;
        @ApiModelProperty("客户名称")
        private String customerName;
        /**
         * 收件人
         */
        @ApiModelProperty(value = "收件人")
        @TableField("addressee")
        private String addressee;
        /**
         * 收件人电话
         */
        @ApiModelProperty(value = "收件人电话")
        @TableField("receiving_number")
        private String receivingNumber;
        @ApiModelProperty("备注")
        private String remarks;

        /**
         * 收件地址
         */
        @ApiModelProperty(value = "收件地址")
        @TableField("receiving_address")
        private String receivingAddress;
    }

    @Getter
    @Setter
    public static class PrintProductInfo {

        @ApiModelProperty("产品编码")
        private String pdCode;
        @ApiModelProperty("SKU编码")
        private String skuPdCode;
        @ApiModelProperty("产品名称")
        private String pdCnName;

        /**
         * 产品型号中文
         */
        @ApiModelProperty("产品型号中文")
        private String pdCnModel;
        /**
         * 仓库名称
         */
        @ApiModelProperty("仓库名称")
        private String warehouseName;
        /**
         * 数量
         */
        @ApiModelProperty("数量")
        @NoFormatBigDecimal
        private BigDecimal count;

        @ApiModelProperty("单价")
        private BigDecimal unitPrice;

        @ApiModelProperty("单位")
        private String meterUnitName;

        @ApiModelProperty(value = "打包包装数量")
        private BigDecimal packageCount;

        @ApiModelProperty(value = "包装单位")
        private String packageUnit;
    }
}
