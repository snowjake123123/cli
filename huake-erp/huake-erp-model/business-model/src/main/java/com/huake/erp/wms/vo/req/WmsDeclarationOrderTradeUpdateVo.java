package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 修改报关单交易信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("修改报关单交易信息入参对象")
public class WmsDeclarationOrderTradeUpdateVo {

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.WmsDeclarationOrderTradeUpdateVo.id}")
    private Long id;

    /**
     * 报关单额外数据
     */
    @ApiModelProperty("保费")
    private BigDecimal premium;

    /**
     * 报关单额外数据
     */
    @ApiModelProperty("运费")
    private BigDecimal freight;

    /**
     * 报关单额外数据
     */
    @ApiModelProperty("杂费")
    private BigDecimal incidentals;
}
