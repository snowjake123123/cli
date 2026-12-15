package com.huake.erp.business.vo.resp.crm;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 客户跟进方式分析报表顶部数据设置
 *
 * @author heyangyang
 * @since 2025-04-23
 */
@Getter
@Setter
@ApiModel(value = "CrmStatisticCountRespVo", description = "成交客户分析表返回数据")
public class CrmStatisticCountRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6432501933090079930L;

    @ApiModelProperty("跟进方式名称")
    private String name;

    @ApiModelProperty("数量")
    private Integer count = 0;

    @ApiModelProperty("占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal proportion = BigDecimal.ZERO;

}
