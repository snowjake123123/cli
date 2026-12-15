package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;

/**
 * @author kimi
 * @since 2024-04-03
 */

@Getter
@Setter
@ToString
@ApiModel("销售订单产品库存校验入参")
@AllArgsConstructor
@NoArgsConstructor
public class BizOrderProductSubmitCheckVo {

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    @NotBlank(message = "{NotBlank.BizOrderProductSubmitCheckVo.pdCode}")
    private String pdCode;
    /**
     * 数量
     */
    @ApiModelProperty(value = "数量")
    private BigDecimal count;
}
