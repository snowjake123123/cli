package com.huake.erp.bp.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 供货商档案详细信息视图
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BpSupplierArchivesDetailsVo", description = "供货商档案详细信息视图")
public class BpSupplierArchivesDetailsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7519552563518305777L;

    @ApiModelProperty("主键id")
    private Long detailsId;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("地理区域")
    private String region;

    @ApiModelProperty("所属国家")
    private String countryName;

    @ApiModelProperty("所属国家id")
    private Integer countryId;

    @ApiModelProperty("所属省份|所在州id")
    private Integer provinceId;

    @ApiModelProperty("所属省份|所在州")
    private String provinceName;

    @ApiModelProperty("所在城市id")
    private Integer cityId;

    @ApiModelProperty("所在城市")
    private String cityName;

    @ApiModelProperty("经营地址")
    private String businessAddress;

    @ApiModelProperty("生产地址")
    private String productionAddress;

    @ApiModelProperty("邮政编码")
    private String postCode;

    @ApiModelProperty("公司总机")
    private String telephone;

    @ApiModelProperty("旗下品牌")
    private String subBrand;

    @ApiModelProperty("统一社会信用代码")
    private String certificatesNo;

    @Size(max = 64, message = "{Size.BpSupplierArchivesDetailsVo.legalPerson}")
    @ApiModelProperty("法人代表")
    private String legalPerson;

    @ApiModelProperty("成立日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;

    @ApiModelProperty("注册资本")
    private String registeredCapital;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("经营范围")
    private String businessScope;

    @ApiModelProperty("公司简介")
    private String companyProfile;

    @ApiModelProperty("付款条件 0：按订单付款 1：指定日期付款 2：按账期付款")
    private Integer paymentClause;

    @ApiModelProperty("付款日期(天)")
    private Integer paymentDateDay;

    @ApiModelProperty("付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @ApiModelProperty("账期 天数")
    private Integer paymentDays;

    @ApiModelProperty("自定义条件")
    private String customizeCondition;

    @ApiModelProperty("主营行业")
    private List<Long> industryIds;
}
