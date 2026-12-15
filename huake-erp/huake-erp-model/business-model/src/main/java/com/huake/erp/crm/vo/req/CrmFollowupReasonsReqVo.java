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
 * 查询单个客户待跟进原因分组的请求。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmFollowupReasonsReqVo", description = "待跟进原因分组查询条件")
public class CrmFollowupReasonsReqVo extends PageVO {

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
}
