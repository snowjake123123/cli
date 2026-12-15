package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizOrderTransPlanCard;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 运输方案调整
 *
 * @author heyangyang
 * @since 2023-05-24
 */
@Getter
@Setter
@ApiModel("运输方案调整")
public class BizOrderTransPlanEditVo implements Serializable {

    @ApiModelProperty(value = "订单主键id")
    @NotNull(message = "{NotNull.BizOrderTransPlanEditVo.id}")
    private Long id;

    /**
     * 运输方案卡片
     */
    @ApiModelProperty("运输方案卡片")
    @Valid
    private List<BizOrderTransPlanCard> cards;
}
