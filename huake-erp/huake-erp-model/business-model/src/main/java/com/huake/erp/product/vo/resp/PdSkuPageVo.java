package com.huake.erp.product.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.BaseVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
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
 * 产品供货商关联表(PdInfoSku)详情类
 *
 * @author kimi
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PdSkuPageVo", description = "产品sku")
public class PdSkuPageVo extends BaseVo {


    @Serial
    private static final long serialVersionUID = 2417854132460604791L;

    @ApiModelProperty("skuPdId")
    private Long skuPdId;


    @ApiModelProperty("产品sku编码")
    private String skuPdCode;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品spu编码")
    private String pdCode;
    /**
     * 产品中文名
     */
    @ApiModelProperty("产品中文名")
    private String pdCnName;


    private String categoryCnName;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsPdCn;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    private String supplierCode;

    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    private String supplierName;
    /**
     * 供货等级
     */
    @ApiModelProperty("供货等级,1-A,2-B,3-C,4-D")
    private Integer supplyGrade;
    /**
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    private Integer pdType;

    private Integer isEnabled;


    private String supplierTypeName;
    /**
     * 厂家货号
     */
    @ApiModelProperty("厂家货号")
    private String manufacturerNo;
    /**
     * 生产周期
     */
    @ApiModelProperty("生产周期")
    private String productionCycle;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 补充规格
     */
    @ApiModelProperty("补充规格")
    private String replenishSpecs;


    @ApiModelProperty("是否被引用")
    private Boolean isCitations = Boolean.FALSE;

    /**
     * 条码总数：有效 SKU 为数字（含 0）；SKU 失效或无 SKU 为 null，前端显示 —
     */
    @ApiModelProperty("条码总数，有效SKU为数字(含0)，失效为null")
    private Long barcodeCount;

    /**
     * 中文规格+补充规格
     */
    @ApiModelProperty("中文规格+补充规格")
    private String allSpecs;


    @ApiModelProperty("创建人")
    private String createName;


    @ApiModelProperty("创建人id")
    private Long createBy;


    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;


    @ApiModelProperty("指导价")
    private List<PdPriceSku> priceList;


    @ApiModelProperty("包装信息")
    private List<PdPackage> packageInfos;

    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResp;
}

