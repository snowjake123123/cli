package com.huake.erp.business.vo.req.purchase;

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
 * 采购变更单列表查询条件
 *
 * @author 杨海生
 * @since 2026-2-27
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购变更单列表查询条件")
public class BizPurchaseOrderChangeReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty("单据状态漏斗（1-未完成，2-执行中，3-已完成）")
    private List<Integer> orderStatus;

    @ApiModelProperty("审批状态漏斗")
    private List<String> flowState;

    @ApiModelProperty("变更人漏斗多选查询")
    private List<Long> preparedByList;

    @ApiModelProperty("采购制单人漏斗多选查询")
    private List<Long> sourcePreparedBys;

    @ApiModelProperty("单据日期排序标记；0:降序，1:升序")
    private Integer createDateSortMark;

    @ApiModelProperty("创建时间排序标记；0:降序，1:升序")
    private Integer createTimeSortMark;
}
