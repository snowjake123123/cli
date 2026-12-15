package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 从租户导入用户-源组织用户分页查询响应
 *
 * @author kimi
 * @since 2024-10-24
 */
@Getter
@Setter
@ToString
@ApiModel(value = "UserImportFromTenantPageVo", description = "从租户导入用户-源组织用户分页查询响应")
public class UserImportFromTenantPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -488890519263246515L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("头像url")
    private String avatar;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("工作电话")
    private String phoneNumber;

    @ApiModelProperty("工作邮箱")
    private String userEmail;

    @ApiModelProperty("身份证号")
    private String idCardNumber;

    @ApiModelProperty("账号状态 0启用 1禁用")
    private Integer userStatus;
}
