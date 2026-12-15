package com.huake.erp.business.vo.resp.cancel;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.cancel.BizOrderCancelTask;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 订单作废任务VO
 *
 * @author xiaokang
 * @since 2024-11-11 13:34:08
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizOrderCancelTaskVO", description = "订单作废任务VO")
public class BizOrderCancelTaskVO extends BizOrderCancelTask {

    @Serial
    private static final long serialVersionUID = -30320174631145275L;

    @ApiModelProperty("类型0-作废 1-关闭")
    private Integer flowType;

    @ApiModelProperty("发起人ID")
    private Long flowCreateBy;

    @ApiModelProperty("发起人名称")
    private String flowCreateName;

    @ApiModelProperty("发起时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date flowCreateTime;

    @ApiModelProperty("发起订单ID")
    private Long sourceOrderId;

    @ApiModelProperty("发起订单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("发起订单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源订单原状态")
    private Integer sourceOrderStatus;

    @ApiModelProperty("作废类型 0-内部原因 1-外部原因 2-其他原因")
    private Integer cancelType;

    @ApiModelProperty("作废理由")
    private String cancelReason;

}


