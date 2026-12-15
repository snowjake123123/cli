package com.huake.erp.business.vo.req.change;

import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 销售订单变更信息下游请求入参
 *
 * @author kimi
 * @since 2026-02-27
 **/
@Data
@ApiModel("销售订单变更信息下游请求入参")
public class BizSaleChangeReqVo {

    @ApiModelProperty("销售订单ID")
    private Long saleOrderId;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;
    /**
     * @see BizChangeTypeEnum
     */
    @ApiModelProperty("变更类型")
    private List<Integer> changeTypes;

    @ApiModelProperty("出口订单变更信息")
    private ExportChangeReqVo exportChangeReqVo;

    @ApiModelProperty("内销订单变更信息")
    private DomesticChangeReqVo domesticChangeReqVo;


    @Data
    public static class ExportChangeReqVo {
        @ApiModelProperty("出口订单基本信息")
        private BizExportOrderBase exportOrderBase;

        @ApiModelProperty("出口订单产品信息")
        private List<BizExportOrderProduct> products;

        @ApiModelProperty("新增的产品集合（完整产品对象）")
        private List<BizExportOrderProduct> addedProducts;

        @ApiModelProperty("删除的产品集合（完整产品对象）")
        private List<BizExportOrderProduct> deletedProducts;
    }

    @Data
    public static class DomesticChangeReqVo {
        @ApiModelProperty("内销订单基本信息")
        private BizDomesticOrderBase domesticOrderBase;

        @ApiModelProperty("内销订单产品信息")
        private List<BizDomesticOrderProduct> products;

        @ApiModelProperty("新增的产品集合（完整产品对象）")
        private List<BizDomesticOrderProduct> addedProducts;

        @ApiModelProperty("删除的产品集合（完整产品对象）")
        private List<BizDomesticOrderProduct> deletedProducts;
    }

}
