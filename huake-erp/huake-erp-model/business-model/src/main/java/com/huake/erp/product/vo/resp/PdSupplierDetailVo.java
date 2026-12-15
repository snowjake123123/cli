package com.huake.erp.product.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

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
@ApiModel(value = "PdSupplierDetailVo", description = "产品供货商关联表-详情类")
public class PdSupplierDetailVo extends BaseVo {

    @Serial
    private static final long serialVersionUID = 4643331000907574473L;

    @ApiModelProperty("id，主键，新增必填修改不填")
    private Long id;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 关联产品id
     */
    @ApiModelProperty("关联产品id")
    private Long relatedPdId;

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
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;
    private Integer isEnabled;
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
}

