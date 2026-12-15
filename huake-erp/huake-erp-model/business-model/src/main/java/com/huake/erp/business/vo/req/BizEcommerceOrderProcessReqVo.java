package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;

/**
 * 电商订单流程入参
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单流程入参")
public class BizEcommerceOrderProcessReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("流程id")
    private Long instanceId;

    @Valid
    @ApiModelProperty("单据数据")
    private BizEcommerceOrderApprovalReqVo orderInfo;
}
