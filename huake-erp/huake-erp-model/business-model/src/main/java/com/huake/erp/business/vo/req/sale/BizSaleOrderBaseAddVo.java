package com.huake.erp.business.vo.req.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 销售订单增加父类
 *
 * @author heyangyang
 * @since 2026-03-16
 */

@Getter
@Setter
@ToString
@ApiModel(value = "BizSaleOrderBaseAddVo", description = "销售订单增加父类")
public class BizSaleOrderBaseAddVo implements Serializable {

    @ApiModelProperty("销售订单ID")
    @NotNull(message = "{NotNull.BizSaleOrderBaseAddVo.id}")
    private Long id;

    @ApiModelProperty("变更单ID")
    @NotNull(message = "{NotNull.BizSaleOrderBaseAddVo.versionId}")
    private Long versionId;


}
