package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 收款列表查询条件
 *
 * @author heyangyang
 * @since 2023-06-20
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("收款单查询条件")
public class FmsCollectionPageReqVo extends FmsForeignExchangeToBillPageReqVo {

    @Serial
    private static final long serialVersionUID = 5274027021190462584L;


    /**
     * 单据状态 0未完成1 3已完成
     */
    @ApiModelProperty("单据状态 1 未完成  4 已完成")
    private List<Integer> status;

    /**
     * 单据日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "单据日期排序 asc 升序  desc降序")
    private String orderDateSort;

    /**
     * 是否红冲单据 true 是 false 否
     */
    @ApiModelProperty("是否红冲单据 true 是 false 否")
    private List<Boolean> isRedBillList;
    /**
     * 审核状态
     */
    @ApiModelProperty(value = "审核状态")
    private List<Integer> flowStateList;

    @ApiModelProperty("关联的订单id")
    private List<Long> orderIdList;
}
