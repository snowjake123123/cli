package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 成交客户分析表返回数据
 *
 * @author heyangyang
 * @since 2025-05-15
 */

@Getter
@Setter
@ApiModel(value = "CrmDealStatisticRespVo", description = "成交客户分析表返回数据")
public class CrmDealStatisticRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2548808684329822682L;

    @ApiModelProperty("客户分布(国家信息)")
    private CrmDealStatisticCountRespVo country;

    @ApiModelProperty("客户来源")
    private CrmDealStatisticCountRespVo customerSource;

    @ApiModelProperty("关注产品")
    private CrmDealStatisticCountRespVo attentionProduct;

    @ApiModelProperty("主营行业")
    private CrmDealStatisticCountRespVo mainBusinessIndustry;

    @ApiModelProperty("客户类型")
    private CrmDealStatisticCountRespVo customerType;

    @ApiModelProperty("业务类型")
    private CrmDealStatisticCountRespVo businessType;

}
