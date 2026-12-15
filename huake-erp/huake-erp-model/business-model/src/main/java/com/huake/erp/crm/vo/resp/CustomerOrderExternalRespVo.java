package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 订单等调用接口数据返回值
 *
 * @author heyangyang
 * @since 2023-03-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CustomerExternalVo", description = "订单等调用接口数据返回值")
public class CustomerOrderExternalRespVo extends CrmCustomerListVo {

    private static final long serialVersionUID = -858407408641325790L;

    /**
     * 城市信息
     */
    @ApiModelProperty("城市信息")
    private String cityName;

    /**
     * 区域id
     */
    @ApiModelProperty("区域id")
    private Integer region;
    /**
     * 区域名称
     */
    @ApiModelProperty("区域名称")
    private String regionName;
    /**
     * 所属省份|所在州
     */
    @ApiModelProperty("所属省份|所在州 id")
    private Integer provinceId;
    /**
     * 所属省份|所在州 名称
     */
    @ApiModelProperty("所属省份|所在州 名称")
    private String provinceName;
    /**
     * 所在城市
     */
    @ApiModelProperty("所在城市 id")
    private Integer cityId;
}
