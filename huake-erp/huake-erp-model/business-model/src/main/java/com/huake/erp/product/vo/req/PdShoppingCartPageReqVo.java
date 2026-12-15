package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 购物车分页请求 VO
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PdShoppingCartPageReqVo", description = "购物车分页请求")
public class PdShoppingCartPageReqVo extends PageVO implements Serializable {

    /**
     * 用户 ID（从登录信息获取，不需要前端传参）
     */
    @ApiModelProperty(value = "用户 ID", hidden = true)
    private Long userId;

    /**
     * 租户 ID（从登录信息获取，不需要前端传参）
     */
    @ApiModelProperty(value = "租户 ID", hidden = true)
    private Long tenantId;

    /**
     * 组织 ID（从登录信息获取，不需要前端传参）
     */
    @ApiModelProperty(value = "组织 ID", hidden = true)
    private Long orgId;

}
