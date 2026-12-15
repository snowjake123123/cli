package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 供货商档案基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("bp_supplier_archives_base")
@ApiModel("供货商档案基础信息实体类")
public class BpSupplierArchivesBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = -1607519154574961110L;

    @TableId(value = "supplier_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("供货商id")
    private Long supplierId;

    @TableField("supplier_code")
    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @TableField("supplier_name")
    @ApiModelProperty("供货商名称")
    private String supplierName;

    @TableField("supplier_short_name")
    @ApiModelProperty("供货商简称")
    private String supplierShortName;

    @TableField("supplier_level")
    @ApiModelProperty("供货商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    private Integer supplierLevel;

    @TableField("supplier_website")
    @ApiModelProperty("供货商官网")
    private String supplierWebsite;

    @TableField("company_type")
    @ApiModelProperty("企业类型;1:有限公司，2:有限责任公司，3:股份有限公司")
    private Integer companyType;

    @TableField("operate_type")
    @ApiModelProperty("经营类型;1:生产型，2:贸易型，3:研发型，4:工贸一体")
    private Integer operateType;

    @TableField("taxpayer_certification")
    @ApiModelProperty("纳税人资质;1:一般纳税人，2:小规模纳税人")
    private Integer taxpayerCertification;

    @TableField("staff_size")
    @ApiModelProperty("人员规模;1:0-20,  2:21-100,  3:101-300,  4:301以上")
    private Integer staffSize;

    @TableField("main_product")
    @ApiModelProperty("主营产品;多个逗号分隔")
    private String mainProduct;

    @TableField("status")
    @ApiModelProperty("启用禁用 0启用 2回收站")
    private Integer status;

    @TableField("org_id")
    @ApiModelProperty("组织机构id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField("supplier_type")
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    @TableField("data_source")
    @ApiModelProperty("数据来源 0：新增 1：导入")
    private Integer dataSource;

    @TableField("perfection_rate")
    @ApiModelProperty("档案完善率")
    private String perfectionRate;

}
