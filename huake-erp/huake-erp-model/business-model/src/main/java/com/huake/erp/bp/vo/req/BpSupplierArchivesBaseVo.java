package com.huake.erp.bp.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 供货商档案基础信息视图
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BpSupplierArchivesBaseVo", description = "供货商档案基础信息视图")
public class BpSupplierArchivesBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1804860243291354626L;

    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @Size(max = 255, message = "{Size.BpSupplierArchivesBaseVo.supplierName}")
    @ApiModelProperty("供货商名称")
    @NotBlank(message = "{NotBlank.BpSupplierArchivesBaseVo.supplierName}")
    private String supplierName;

    @ApiModelProperty("供货商简称")
    private String supplierShortName;

    @ApiModelProperty("分管人id")
    @NotEmpty(message = "{NotEmpty.BpSupplierArchivesBaseVo.chargeUserIds}")
    private List<Long> chargeUserIds;

    @ApiModelProperty("供货商分类id")
    private List<Long> categoryIds;

    @ApiModelProperty("供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    private Integer supplierLevel;

    @ApiModelProperty("供货商官网")
    private String supplierWebsite;

    @ApiModelProperty("企业类型;1:有限公司，2:有限责任公司，3:股份有限公司")
    private Integer companyType;

    @ApiModelProperty("经营类型;1:生产型，2:贸易型，3:研发型，4:工贸一体")
    private Integer operateType;

    @ApiModelProperty("纳税人资质;1:一般纳税人，2:小规模纳税人")
    private Integer taxpayerCertification;

    @ApiModelProperty("人员规模;1:0-20,  2:21-100,  3:101-300,  4:301以上")
    private Integer staffSize;

    @ApiModelProperty("主营产品;多个逗号分隔")
    private String mainProduct;

    @ApiModelProperty("启用禁用 0启用 1禁用")
    private Integer status;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("跟单员id")
    private Long followerId;
}
