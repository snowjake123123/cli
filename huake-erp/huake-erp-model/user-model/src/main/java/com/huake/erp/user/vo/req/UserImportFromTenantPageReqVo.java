package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 从租户导入用户-源组织用户分页查询请求
 *
 * @author kimi
 * @since 2024-10-24
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "UserImportFromTenantPageReqVo", description = "从租户导入用户-源组织用户分页查询请求")
public class UserImportFromTenantPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -488890519263246514L;

    @ApiModelProperty("源组织id（必填，要从中导入用户的组织）")
    private Long sourceOrgId;

    @ApiModelProperty("账号状态 0启用 1禁用，为空查询全部")
    private Integer userStatus;

    @ApiModelProperty("目标组织id（为空则默认当前用户所在组织，用于过滤已存在用户）")
    private Long targetOrgId;
}
