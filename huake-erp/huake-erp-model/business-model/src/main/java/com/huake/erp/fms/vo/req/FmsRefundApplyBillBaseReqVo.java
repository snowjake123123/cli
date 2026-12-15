package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 退款申请单查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel("退款申请单查询参数实体类")
public class FmsRefundApplyBillBaseReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7060294891620941942L;

    @ApiModelProperty("单据状态")
    private List<Integer> billStatus;

    @ApiModelProperty("审核状态")
    private List<Integer> flowStatus;

    @ApiModelProperty("退款状态")
    private List<Integer> refundStatus;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("排序：1降序 2升序")
    private Integer sortMark;

}
