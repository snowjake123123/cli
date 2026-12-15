package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-12-05
 */

@Getter
@Setter
@ToString
@ApiModel("售后服务单，提交审核入参对象")
public class BizAfterSalesOrderApprovalReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3563324357505749530L;

    @ApiModelProperty(value = "流程id")
    @NotNull(message = "{NotNull.BizAfterSalesOrderApprovalReqVo.instanceId}")
    private Long instanceId;

    @ApiModelProperty(value = "审核内销订单对象列表")
    private BizAfterSalesOrderUpsertReqVo orderInfo;
}
