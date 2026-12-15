package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 统计基础表
 *
 * @author heyangyang
 * @since 2024-06-20
 */
@Setter
@Getter
public class CustomerStatisticBaseRespVo {

    /**
     *  名称
     */
    @ApiModelProperty(value = "名称")
    private String name;

    /**
     * 数量
     */
    @ApiModelProperty(value = "数量")
    private Long value;

    /**
     * 百分比
     */
    @ApiModelProperty(value = "百分比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal percent;

}
