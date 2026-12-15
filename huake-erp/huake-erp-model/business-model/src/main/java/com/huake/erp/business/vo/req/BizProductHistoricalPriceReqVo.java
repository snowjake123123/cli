package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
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
 * 报价单相关产品历史价查询参数对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("报价单相关产品历史价查询参数对象")
public class BizProductHistoricalPriceReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2688369690511205088L;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("单据类型")
    private List<Integer> orderTypes;

    @ApiModelProperty("制单人")
    private List<Long> preparedByList;

    @ApiModelProperty("单据状态")
    private List<Integer> orderStatuses;

    @ApiModelProperty("排序标记(asc:正序，desc：倒序)")
    private String sortMark;

    @ApiModelProperty("排序字段，0：单据日期，1：本位币金额")
    private Integer sortField;

}
