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
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 承运商档案详细信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("bp_carrier_archives_details")
@ApiModel(value = "承运商档案详细信息表")
public class BpCarrierArchivesDetails extends BaseModel {
    @Serial
    private static final long serialVersionUID = 7921743912457675284L;


    @TableId(value = "details_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主键id")
    private Long detailsId;

    @ApiModelProperty(name = "承运商id")
    @TableField("carrier_id")
    private Long carrierId;

    @ApiModelProperty(name = "地理区域")
    @TableField("region")
    private String region;

    @ApiModelProperty(name = "所属国家id")
    @TableField(value = "country_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long countryId;

    @ApiModelProperty(name = "所属省份|所在州id")
    @TableField(value = "province_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long provinceId;

    @ApiModelProperty(name = "所在城市id")
    @TableField(value = "city_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long cityId;

    @ApiModelProperty(name = "所属国家")
    @TableField(value = "country_name", updateStrategy = FieldStrategy.ALWAYS)
    private String countryName;

    @ApiModelProperty(name = "所属省份|所在州")
    @TableField(value = "province_name", updateStrategy = FieldStrategy.ALWAYS)
    private String provinceName;

    @ApiModelProperty(name = "所在城市")
    @TableField(value = "city_name", updateStrategy = FieldStrategy.ALWAYS)
    private String cityName;

    @ApiModelProperty(name = "经营地址")
    @TableField("business_address")
    private String businessAddress;

    @ApiModelProperty(name = "邮政编码")
    @TableField("post_code")
    private String postCode;

    @ApiModelProperty(name = "法人代表")
    @TableField("legal_person")
    private String legalPerson;

    @ApiModelProperty(name = "统一社会信用代码")
    @TableField("certificates_no")
    private String certificatesNo;

    @ApiModelProperty(name = "成立日期")
    @TableField("establish_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;

    @ApiModelProperty(name = "注册资本")
    @TableField("registered_capital")
    private String registeredCapital;

    @TableField(value = "currency_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty(name = "付款条件 0：按订单付款 1：指定日期付款 2：按账期付款")
    @TableField("payment_clause")
    private Integer paymentClause;

    @ApiModelProperty(name = "付款日期(天)")
    @TableField(value = "payment_date_day", updateStrategy = FieldStrategy.ALWAYS)
    private Integer paymentDateDay;

    @ApiModelProperty(name = "付款日期(月 0：上月 1：本月)")
    @TableField(value = "payment_date_month", updateStrategy = FieldStrategy.ALWAYS)
    private Integer paymentDateMonth;

    @ApiModelProperty(name = "账期 天数")
    @TableField(value = "payment_days", updateStrategy = FieldStrategy.ALWAYS)
    private Integer paymentDays;

    @ApiModelProperty(name = "经营范围")
    @TableField("business_scope")
    private String businessScope;

    @ApiModelProperty(name = "备注")
    @TableField("remarks")
    private String remarks;
}
