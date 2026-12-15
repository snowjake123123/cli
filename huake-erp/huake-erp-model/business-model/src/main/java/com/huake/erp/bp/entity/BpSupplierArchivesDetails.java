package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 供货商档案详细信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Getter
@Setter
@ToString
@TableName("bp_supplier_archives_details")
@ApiModel("供货商档案详细信息实体类")
public class BpSupplierArchivesDetails extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8610862417063719620L;

    @TableId(value = "details_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long detailsId;

    @TableField("supplier_id")
    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @TableField("region")
    @ApiModelProperty(value = "地理区域")
    private String region;

    @TableField(value = "country_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "所属国家id")
    private Integer countryId;

    @TableField(value = "country_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "所属国家")
    private String countryName;

    @TableField(value = "province_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "所属省份|所在州id")
    private Integer provinceId;

    @TableField(value = "province_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "所属省份|所在州")
    private String provinceName;

    @TableField(value = "city_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "所在城市id")
    private Integer cityId;

    @TableField(value = "city_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "所在城市")
    private String cityName;

    @TableField("business_address")
    @ApiModelProperty(value = "经营地址")
    private String businessAddress;

    @TableField("production_address")
    @ApiModelProperty(value = "生产地址")
    private String productionAddress;

    @TableField("post_code")
    @ApiModelProperty(value = "邮政编码")
    private String postCode;

    @TableField("telephone")
    @ApiModelProperty(value = "公司总机")
    private String telephone;

    @TableField("sub_brand")
    @ApiModelProperty(value = "旗下品牌")
    private String subBrand;

    @TableField("certificates_no")
    @ApiModelProperty(value = "统一社会信用代码")
    private String certificatesNo;

    @TableField("legal_person")
    @ApiModelProperty(value = "法人代表")
    private String legalPerson;

    @TableField("establish_date")
    @ApiModelProperty(value = "成立日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;

    @TableField("registered_capital")
    @ApiModelProperty(value = "注册资本")
    private String registeredCapital;

    @TableField(value = "currency_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("business_scope")
    @ApiModelProperty(value = "经营范围")
    private String businessScope;

    @TableField("company_profile")
    @ApiModelProperty(value = "公司简介")
    private String companyProfile;

    @TableField("payment_clause")
    @ApiModelProperty(value = "付款条件 0：按订单付款 1：指定日期付款 2：按账期付款")
    private Integer paymentClause;

    @TableField(value = "payment_date_day", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "付款日期(天)")
    private Integer paymentDateDay;

    @TableField(value = "payment_date_month", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @TableField(value = "payment_days", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "账期 天数")
    private Integer paymentDays;

    @TableField(value = "customize_condition", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义条件")
    private String customizeCondition;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
