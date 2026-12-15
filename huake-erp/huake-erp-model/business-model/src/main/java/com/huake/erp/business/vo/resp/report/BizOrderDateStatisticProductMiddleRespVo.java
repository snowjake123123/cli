package com.huake.erp.business.vo.resp.report;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 产品分类占比及金额
 *
 * @author heyangyang
 * @since 2024-11-02
 */
@Getter
@Setter
public class BizOrderDateStatisticProductMiddleRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品分类中文名称")
    private String categoryName;

    @ApiModelProperty("产品金额")
    private BigDecimal productAmount = BigDecimal.ZERO;

    @ApiModelProperty("产品数量")
    private BigDecimal productNum = BigDecimal.ZERO;

    @ApiModelProperty("产品占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal productRate = BigDecimal.ZERO;

}
