package com.huake.erp.wms.vo.resp;

import com.alibaba.fastjson2.annotation.JSONField;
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
 * 其他出入库单
 *
 * @author kimi
 * @since 2024-06-12
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "WmsOtherPrintVo", description = "WmsOtherPrintVo")
public class WmsOtherPrintVo extends PrintModel {
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("基本信息")
    private PrintBaseInfo baseInfo;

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
        /**
         * 业务类型
         */
        @ApiModelProperty("业务类型")
        private String businessTypeName;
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
        private String count;
        @ApiModelProperty("单价")
        private BigDecimal unitPrice;
        @ApiModelProperty("单位")
        private String meterUnitName;
    }
}
