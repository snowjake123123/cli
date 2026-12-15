package com.huake.erp.product.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 产品供货商关联表(PdInfoSku)更新类
 *
 * @author kimi
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "PdSkuUpsertVo", description = "产品供货商关联表-更新类")
public class PdSkuUpsertVo {
    @ApiModelProperty("id，主键，新增必填修改不填")
    private Long skuPdId;

    @ApiModelProperty("产品sku编码")
    private String skuPdCode;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @ApiModelProperty("供货等级;1:A级，2:B级，3:C级，4:D级")
    private Integer supplyGrade;
    /**
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    @NotNull(message = "{NotNull.PdSkuUpsertVo.supplierType}")
    private Integer supplierType;

    private Integer isEnabled;
    /**
     * 厂家货号
     */
    @ApiModelProperty("厂家货号")
    @Size(message = "{Size.PdSkuUpsertVo.manufacturerNo}", max = 100)
    private String manufacturerNo;
    /**
     * 交货周期
     */
    @ApiModelProperty("交货周期")
    @Size(message = "{Size.PdSkuUpsertVo.productionCycle}", max = 6)
    private String productionCycle;

    @ApiModelProperty("补充规格")
    @Size(message = "{Size.PdSkuUpsertVo.replenishSpecs}", max = 255)
    private String replenishSpecs;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @Size(message = "{Size.PdSkuUpsertVo.remarks}", max = 255)
    private String remarks;

    @ApiModelProperty("指导价")
    private List<PdPriceSku> priceList;

    @ApiModelProperty("包装信息")
    private List<PdPackage> packageInfos;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;
}

