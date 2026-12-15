package com.huake.erp.wms.vo.resp.entry;

import com.alibaba.fastjson2.annotation.JSONField;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 入库单
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsEntryInfoVo", description = "WmsEntryInfoVo")
public class WmsEntryPrintVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("入库单打印基本信息")
    private PrintBaseInfo baseInfo;

    @ApiModelProperty("产品信息")
    private List<PrintProductInfo> products;

    @Getter
    @Setter
    public static class PrintBaseInfo {
        @ApiModelProperty("制单人")
        private String preparedName;

        @ApiModelProperty("单据编号")
        private String billCode;
        @ApiModelProperty("源单编号")
        private String sourceBillCode;
        @ApiModelProperty("销售订单编号")
        private String saleOrderCode;

        @ApiModelProperty("单据编号-创建时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date billDate;
    }

    @Getter
    @Setter
    public static class PrintProductInfo {

        @ApiModelProperty("产品编码")
        private String pdCode;
        @ApiModelProperty("产品名称")
        private String pdCnName;
        @ApiModelProperty("SKU编码")
        private String skuPdCode;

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
         * 入库数量
         */
        @ApiModelProperty("入库数量")
        @NoFormatBigDecimal
        private String warehouseEntryCount;
        @ApiModelProperty("入库单价")
        private BigDecimal entryUnitPrice;
        @ApiModelProperty(value = "包装件数")
        private Integer packageNum;

        @ApiModelProperty(value = "包装方式")
        private String packageModes;

        @ApiModelProperty(value = "包装数量")
        private BigDecimal packageCount;

        @ApiModelProperty(value = "包装单位")
        private String packageUnit;
    }
}
