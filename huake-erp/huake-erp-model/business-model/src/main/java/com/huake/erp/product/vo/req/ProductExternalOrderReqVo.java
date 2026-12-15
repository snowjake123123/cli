package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 订单产品查询条件
 *
 * @author heyangyang
 * @since 2023-03-02
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductExternalOrderReqVo", description = "订单产品查询条件")
public class ProductExternalOrderReqVo implements Serializable {

    /**
     * 产品类型 0:在售 1:下架
     */
    @ApiModelProperty(value = "产品类型 0:在售 1:下架", hidden = true)
    private Integer pdType;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id", hidden = true)
    private Long orgId;

    /**
     * 产品id集合
     */
    @ApiModelProperty("产品id集合")
    private List<Long> pdIds;

}
