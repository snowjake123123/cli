package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 电商订单SKU查询入参
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单SKU查询入参")
public class BizEcommerceOrderSkuListReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "{NotEmpty.BizEcommerceOrderSkuListReqVo.pdIds}")
    @ApiModelProperty("产品档案id集合")
    private List<Long> pdIds;
}
