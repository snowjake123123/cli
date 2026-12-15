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
 * 财务-销项发票-获取内销订单查询
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel("财务-开票申请单-获取内销订单查询实体类")
public class BizSaleOrderOwnerPageVo extends PageVO implements Serializable {

    /**
     * 客户Id
     */
    @ApiModelProperty(value = "客户Id")
    private Long customerId;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 制单人id
     */
    @ApiModelProperty(value = "查询制单人id", hidden = true)
    private List<Long> preparedBys;

    /**
     * 订单id集合
     */
    @ApiModelProperty(value = "根据订单获取数据", hidden = true)
    private List<Long> orderIds;

    /**
     * 开票状态 0 未开票 1 部分开票 1 已开票
     */
    @ApiModelProperty(value = "开票状态 0 未开票 1 部分开票 1 已开票", hidden = true)
    private List<Integer> invoicingStatus;

}
