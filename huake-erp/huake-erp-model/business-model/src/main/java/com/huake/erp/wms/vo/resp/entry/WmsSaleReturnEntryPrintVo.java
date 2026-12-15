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


@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsSaleReturnEntryPrintVo", description = "WmsSaleReturnEntryPrintVo")
public class WmsSaleReturnEntryPrintVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("退货入库单打印基本信息")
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
    }
}
