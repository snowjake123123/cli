package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 电商订单产品分页查询入参
 *
 * @author 杨海生
 * @since 2026-04-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizEcommerceOrderProductPageReqVo", description = "电商订单产品分页查询入参")
public class BizEcommerceOrderProductPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("订单id")
    private Long orderId;
}
