package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 销售订单统计表入参
 *
 * @author kimi
 * @since 2023-12-06
 **/
@ApiModel(value = "BizSaleReportStatisticReqVo", description = "销售订单统计表入参")
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizSaleReportStatisticReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty(value = "制单人ids")
    private List<Long> creators;

    @ApiModelProperty("报价总数排序标记；0:降序，1:升序")
    private Integer quoteCountSortMark;

    @ApiModelProperty("报价总额排序标记；0:降序，1:升序")
    private Integer quoteAmountSortMark;

    @ApiModelProperty("出口总数排序标记；0:降序，1:升序")
    private Integer exportCountSortMark;

    @ApiModelProperty("出口总额排序标记；0:降序，1:升序")
    private Integer exportAmountSortMark;

    @ApiModelProperty("内销总数排序标记；0:降序，1:升序")
    private Integer domesticCountSortMark;

    @ApiModelProperty("内销总额排序标记；0:降序，1:升序")
    private Integer domesticAmountSortMark;

    @ApiModelProperty("订单总数排序标记；0:降序，1:升序")
    private Integer orderCountSortMark;

    @ApiModelProperty("销售总额排序标记；0:降序，1:升序")
    private Integer saleAmountSortMark;

    @ApiModelProperty("销售总额排序标记；0:降序，1:升序")
    private Integer receivedAmountSortMark;

}
