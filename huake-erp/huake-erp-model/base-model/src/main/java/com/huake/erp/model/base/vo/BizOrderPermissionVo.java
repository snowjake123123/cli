package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 订单权限校验vo
 *
 * @author heyangyang
 * @since 2025-06-23
 */

@Getter
@Setter
public class BizOrderPermissionVo extends KeywordVo implements Serializable {

    @ApiModelProperty("订单id")
    private Long orderId;

}
