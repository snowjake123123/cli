package com.huake.erp.bp.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "BpSupplierArchivesDetailsVo", description = "供货商档案详细信息视图")
public class BpCarrierArchivesDetailsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4773880449199406340L;

    @ApiModelProperty("承运商id")
    private Long carrierId;

    @ApiModelProperty("地理区域")
    private String region;

    @ApiModelProperty("所属国家id")
    private Long countryId;

    @ApiModelProperty("所属省份|所在州id")
    private Long provinceId;

    @ApiModelProperty("所在城市id")
    private Long cityId;

    @ApiModelProperty("所属国家")
    private String countryName;

    @ApiModelProperty("所属省份|所在州")
    private String provinceName;

    @ApiModelProperty("所在城市")
    private String cityName;

    @ApiModelProperty("经营地址")
    private String businessAddress;

    @ApiModelProperty("邮政编码")
    private String postCode;

    @ApiModelProperty("法人代表")
    private String legalPerson;

    @ApiModelProperty("统一社会信用代码")
    private String certificatesNo;

    @ApiModelProperty("成立日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;

    @ApiModelProperty("注册资本")
    private String registeredCapital;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("付款条件 0：按订单付款 1：指定日期付款 2：按账期付款")
    private Integer paymentClause;

    @ApiModelProperty("付款日期(天)")
    private Integer paymentDateDay;

    @ApiModelProperty("付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @ApiModelProperty("账期 天数")
    private Integer paymentDays;

    @ApiModelProperty("经营范围")
    private String businessScope;

    @ApiModelProperty("备注")
    private String remarks;

}
