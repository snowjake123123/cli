package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商列表响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-01
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("供货商列表响应视图类")
public class BpSupplierArchivesListPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2574116081378765083L;
    /**
     * 供货商id；主键id
     */
    @ApiModelProperty("供货商id；主键id")
    private Long supplierId;

    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    private String supplierCode;

    /**
     * 供货商分类名称，以 , 分隔
     */
    @ApiModelProperty("供货商分类名称，以 , 分隔")
    private String categoryName;

    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("供货商简称")
    private String supplierShortName;

    /**
     * 供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星
     */
    @ApiModelProperty("供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    private Integer supplierLevel;

    /**
     * 供货商官网
     */
    @ApiModelProperty("供货商官网")
    private String supplierWebsite;

    /**
     * 分管人名称，多个以 ‘,’ 分隔
     */
    @ApiModelProperty("分管人名称，多个以 ‘,’ 分隔")
    private String chargeUserName;

    /**
     * 主营产品;多个逗号分隔
     */
    @ApiModelProperty("主营产品;多个逗号分隔")
    private String mainProduct;

}
