package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 分页查询客户某一类来源待跟进记录的请求。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmFollowupReasonRecordsPageReqVo", description = "待跟进原因来源记录分页条件")
public class CrmFollowupReasonRecordsPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 客户 ID。
     */
    @NotNull
    @ApiModelProperty(value = "客户 ID", required = true)
    private Long customerId;

    /**
     * 查询范围：1 我的客户、2 团队客户。
     */
    @NotNull
    @Min(1)
    @Max(2)
    @ApiModelProperty(value = "查询范围：1我的客户、2团队客户", required = true)
    private Integer scopeType;

    /**
     * 原因类别，仅支持来信、指导建议、日程。
     */
    @NotNull
    @Min(3)
    @Max(5)
    @ApiModelProperty(value = "原因类别：3来信、4指导建议、5日程", required = true)
    private Integer reasonType;

    /**
     * 当前登录用户 ID，由服务端从认证上下文覆盖。
     */
    @ApiModelProperty(hidden = true)
    private Long currentUserId;

}
