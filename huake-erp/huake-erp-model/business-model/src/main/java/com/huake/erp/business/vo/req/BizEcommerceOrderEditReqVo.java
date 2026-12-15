package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 电商订单修改入参
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("电商订单修改入参")
public class BizEcommerceOrderEditReqVo extends BizEcommerceOrderAddReqVo {

    @Serial
    private static final long serialVersionUID = 1L;
}
