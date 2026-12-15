package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 客户冲突字段校验请求VO（输入框失去焦点时调用）
 *
 * @author lwk
 * @since 2026-02-25
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerConflictFieldCheckReqVo", description = "客户冲突字段校验请求VO")
public class CrmCustomerConflictFieldCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户ID（新建客户传null）")
    private Long customerId;

    @ApiModelProperty(value = "冲突字段", required = true)
    @NotBlank(message = "冲突字段不能为空")
    private String field;

    @ApiModelProperty(value = "字段值", required = true)
    @NotBlank(message = "字段值不能为空")
    private String value;
}
