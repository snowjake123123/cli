package com.huake.erp.business.vo.req.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 订单费用删除请求对象
 *
 * @author heyangyang
 * @since 2026-03-16
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("订单费用删除请求对象 入参VO")
public class BizPartialCommonDelReqVo implements Serializable {

    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.BizCostDelReqVo.id}")
    private Long id;

    @ApiModelProperty("要删除的费用id集合")
    @NotEmpty(message = "{NotNull.BizCostDelReqVo.removeIds}")
    private List<Long> removeIds;

}
