package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户信息
 *
 * @author heyangyang
 * @since 2025-05-15
 */

@Getter
@Setter
public class CrmCustomerDealStatisticRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("客户来源")
    private String customerSourceName;

    @ApiModelProperty("关注产品")
    private String focusProduct;

    @ApiModelProperty("客户类型")
    private String customerTypeName;

    @ApiModelProperty("业务类型")
    private String businessTypeName;
}
