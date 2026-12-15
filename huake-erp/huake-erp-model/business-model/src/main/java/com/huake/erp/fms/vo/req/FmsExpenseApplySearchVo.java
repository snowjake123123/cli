package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 费用报销申请单 搜索入参
 *
 * @author xiaokang
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class FmsExpenseApplySearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 905197095866244196L;

    @ApiModelProperty(value = "是否差旅报销申请单", hidden = true)
    private Integer billType;

    @ApiModelProperty("单据状态 0未完成1已完成")
    private List<Integer> applyStatus;

    @ApiModelProperty(name = "付款状态 集合 1已付款 2部分付款 3 未付款")
    private List<Integer> paymentStatus;

    @ApiModelProperty("审核状态 集合")
    private List<Integer> approvalStatus;

    @ApiModelProperty("报销人")
    private List<Long> applicantList;

    @ApiModelProperty("报销人")
    private List<Long> deptList;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

}

