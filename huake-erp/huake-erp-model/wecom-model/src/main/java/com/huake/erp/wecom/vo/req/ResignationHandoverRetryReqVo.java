package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

/**
 * 企业微信ResignationHandoverRetryReqVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverRetryReqVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverRetryReqVo.orgBindId}")
    private Long orgBindId;

    /**
     * 离职继承任务ID。
     */
    @ApiModelProperty(value = "离职继承任务ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverRetryReqVo.handoverTaskId}")
    private Long handoverTaskId;

    /**
     * 指定需要重试的失败明细及新接替人；为空时重试任务下全部可重试明细，
     * 并沿用原接替人。
     */
    @Valid
    @ApiModelProperty("重试明细；为空时重试全部失败明细")
    private List<ResignationHandoverRetryItemReqVo> items = new ArrayList<>();
}
