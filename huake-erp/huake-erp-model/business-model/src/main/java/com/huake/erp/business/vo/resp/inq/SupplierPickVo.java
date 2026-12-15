package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 采购询价单-供货商选择响应VO
 * <p>
 * 按关联、相关、权限范围的顺序返回供货商。
 *
 * @author 杨海生
 * @since 2026-09-07
 */
@Data
@ApiModel(value = "SupplierPickVo", description = "采购询价单供货商选择VO")
public class SupplierPickVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "供货商简称")
    private String supplierShortName;

    @ApiModelProperty(value = "主营产品")
    private String mainProduct;

    @ApiModelProperty(value = "分管人名称，多个以','分隔")
    private String chargeUserName;

    @ApiModelProperty(value = "分组标记 1：关联供货商 2：相关供货商 3：权限范围")
    private Integer segment;

    @ApiModelProperty(value = "该供货商在当前产品下的sku列表（有则带出，用于直接绑定报价行）")
    private List<SkuPickVo> skuList;

    /**
     * 供货商在当前产品下的sku简要信息
     */
    @Data
    @ApiModel(value = "SupplierPickVo.SkuPickVo", description = "供货商在当前产品下的sku信息")
    public static class SkuPickVo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty(value = "sku产品id")
        private Long skuPdId;

        @ApiModelProperty(value = "sku编码")
        private String skuPdCode;

        @ApiModelProperty(value = "厂家货号")
        private String manufacturerNo;

        @ApiModelProperty(value = "供货商类型")
        private Integer supplierType;
    }
}
