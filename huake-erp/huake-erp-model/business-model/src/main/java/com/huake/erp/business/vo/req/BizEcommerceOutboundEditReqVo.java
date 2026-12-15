package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 电商出库单编辑/提交入参
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizEcommerceOutboundEditReqVo", description = "电商出库单编辑提交入参")
public class BizEcommerceOutboundEditReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.Common.id}")
    @ApiModelProperty("电商出库单id")
    private Long billId;

    @Valid
    @ApiModelProperty("基础信息")
    private BizEcommerceOutboundBaseEditVo outboundBase;

    @Valid
    @ApiModelProperty("物流地址信息")
    private BizEcommerceOutboundLogisticsInfoVo logisticsInfo;

    @Valid
    @ApiModelProperty("运输信息")
    private List<BizEcommerceOutboundTransportVo> transportList;
}
