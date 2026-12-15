package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 分页查询企微离职客户继承任务请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ResignationHandoverTaskPageReqVo extends PageVO {

    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverTaskPageReqVo.orgBindId}")
    private Long orgBindId;
}
