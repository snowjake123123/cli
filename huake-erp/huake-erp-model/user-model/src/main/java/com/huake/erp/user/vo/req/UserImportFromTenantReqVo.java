package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 从租户导入用户-导入提交请求
 *
 * @author kimi
 * @since 2024-10-24
 */
@Setter
@Getter
@ToString
@ApiModel(value = "UserImportFromTenantReqVo", description = "从租户导入用户-导入提交请求")
public class UserImportFromTenantReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -488890519263246516L;

    @ApiModelProperty("源组织id（必填）")
    @NotNull(message = "源组织id不能为空")
    private Long sourceOrgId;

    @ApiModelProperty("目标组织id（为空则默认当前用户所在组织）")
    private Long targetOrgId;

    @ApiModelProperty("要导入的用户id列表")
    @NotEmpty(message = "导入用户不能为空")
    private List<Long> userIds;
}
