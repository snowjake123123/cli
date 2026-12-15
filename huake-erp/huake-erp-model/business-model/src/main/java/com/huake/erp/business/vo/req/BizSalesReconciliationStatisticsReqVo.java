package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-04-21
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "销售对账入参筛选条件")
public class BizSalesReconciliationStatisticsReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -1039821115622759213L;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty(value = "单据日期排序标记： 0:降序，1:升序", notes = "0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "订单金额标记： 0:降序，1:升序", notes = "0:降序，1:升序")
    private Integer totalOrderAmountMark;

    @ApiModelProperty(value = "单据类型")
    private List<Integer> orderTypes;

    @ApiModelProperty(value = "单据状态：1未完成 2执行中 3已完成 4 已作废", notes = "1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "制单人id")
    private List<Long> userIds;

    @ApiModelProperty("销售部门ID集")
    private List<Long> deptIds;

    @ApiModelProperty(value = "收款状态集合: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatuses;

    @ApiModelProperty(value = "出运状态集合 0 未出运 1 部分出运  2 已出运")
    private List<Integer> shipmentStatuses;

    @ApiModelProperty(value = "开票状态集合 0 未开票 1 部分开票 2 已开票")
    private List<Integer> invoicedStatuses;

}
