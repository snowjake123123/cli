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
 * 服务商档案详细信息视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-04
 */
@Getter
@Setter
@ToString
@ApiModel("服务商档案详细信息视图类")
public class BpDealingsArchivesDetailsVo implements Serializable {


    @Serial
    private static final long serialVersionUID = -9161077076718591261L;

    @ApiModelProperty(name = "服务商id")
    private Long dealingsId;

    @ApiModelProperty(name = "地理区域")
    private String region;

    @ApiModelProperty(name = "所属国家id")
    private Long countryId;

    @ApiModelProperty(name = "所属省份|所在州id")
    private Long provinceId;

    @ApiModelProperty(name = "所在城市Id")
    private Long cityId;

    @ApiModelProperty(name = "所属国家")
    private String countryName;

    @ApiModelProperty(name = "所属省份|所在州")
    private String provinceName;

    @ApiModelProperty(name = "所在城市")
    private String cityName;

    @ApiModelProperty(name = "经营地址")
    private String businessAddress;

    @ApiModelProperty(name = "邮政编码")
    private String postCode;

    @ApiModelProperty(name = "法人代表")
    private String legalPerson;

    @ApiModelProperty(name = "统一社会信用代码")
    private String certificatesNo;

    @ApiModelProperty(name = "成立日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date establishDate;

    @ApiModelProperty(name = "注册资本")
    private String registeredCapital;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty(name = "付款条件 0：按订单付款 1：指定日期付款 2：按账期付款")
    private Integer paymentClause;

    @ApiModelProperty(name = "付款日期(天)")
    private Integer paymentDateDay;

    @ApiModelProperty(name = "付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @ApiModelProperty(name = "账期 天数")
    private Integer paymentDays;

    @ApiModelProperty(name = "经营范围")
    private String businessScope;

    @ApiModelProperty(name = "备注")
    private String remarks;

}
