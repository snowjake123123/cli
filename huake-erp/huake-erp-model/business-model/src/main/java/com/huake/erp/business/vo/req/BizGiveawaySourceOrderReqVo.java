package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 赠品单查询源销售订单入参
 *
 * @author jiangzc
 * @since 2023-09-20
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("赠品单查询源销售订单入参")
public class BizGiveawaySourceOrderReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2360825304284662766L;
    /**
     * 收款状态集合: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态集合: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatuses;

    /**
     * 入库状态集合: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态集合: 0 未入库 1 部分入库 2 已入库")
    private List<Integer> warehousingStatuses;

    /**
     * 出运状态集合 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty(value = "出运状态集合 0 未出运 1 部分出运  2 已出运")
    private List<Integer> shipmentStatuses;

}
