package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 历史价查询
 *
 * @author heyangyang
 * @since 2023-03-10
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizExportOrderHistoryPriceReqVo", description = "历史价查询")
public class BizExportOrderHistoryPriceReqVo extends PageVO implements Serializable {

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long id;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 出口订单id
     */
    @ApiModelProperty(value = "出口订单id", hidden = true)
    private List<Long> exportOdIds;
}
