package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 导入操作人上下文（异步任务透传用）
 *
 * @author kimi
 * @since 2024-10-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "ImportOperatorContext", description = "导入操作人上下文")
public class ImportOperatorContext implements Serializable {

    @Serial
    private static final long serialVersionUID = -488890519263246521L;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("操作人组织id")
    private Long orgId;

    @ApiModelProperty("操作人id（租户管理员为tenantId）")
    private Long currentUserId;

    @ApiModelProperty("操作人姓名（租户管理员为租户名）")
    private String currentUserName;
}
