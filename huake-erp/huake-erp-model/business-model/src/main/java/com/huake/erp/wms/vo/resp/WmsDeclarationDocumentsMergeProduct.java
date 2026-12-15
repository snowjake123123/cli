package com.huake.erp.wms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2025-07-17
 */
@Getter
@Setter
public class WmsDeclarationDocumentsMergeProduct extends WmsDeclarationDocumentsProduct {

    @ApiModelProperty(value = "产品选择列表")
    private List<ProductSelect> productSelectList;

    @ApiModelProperty(value = "币别下拉列表")
    private Set<String> currencyNameList = new HashSet<>();

    @ApiModelProperty(value = "计量单位下拉列表")
    private Set<String> meterUnitNameList = new HashSet<>();

    private Boolean hasDifferentCurrency = Boolean.FALSE;


    @Getter
    @Setter
    public static class ProductSelect {
        @ApiModelProperty(name = "产品包装快照id")
        private Long packageSnapshotId;

        @ApiModelProperty(value = "包装单位数量")
        private BigDecimal packageCount;

        @ApiModelProperty(value = "包装单位")
        private String packageUnit;

        @ApiModelProperty(value = "产品快照spuId")
        private Long spuSnapshotId;

        @ApiModelProperty(value = "销售订单id")
        @TableField("source_sales_order_id")
        private Long sourceSalesOrderId;

        @ApiModelProperty(value = "销售订单编码")
        @TableField("source_sales_order_code")
        private String sourceSalesOrderCode;

        @ApiModelProperty(value = "产品id")
        private Long pdId;

        @ApiModelProperty(value = "产品编码")
        private String pdCode;

        @ApiModelProperty(value = "产品缩略图")
        private String pdMainPath;

        @ApiModelProperty(value = "产品中文名称")
        private String pdCnName;

        @ApiModelProperty(value = "产品中文型号")
        private String pdCnModel;

        @ApiModelProperty(value = "产品中文规格")
        private String specsCnName;

    }
}
