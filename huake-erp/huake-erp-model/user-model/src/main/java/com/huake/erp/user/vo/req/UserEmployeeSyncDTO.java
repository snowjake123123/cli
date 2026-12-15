package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.Set;

/**
 * 用户系统与员工档案双向同步 DTO
 */
@Data
@ApiModel("用户系统与员工档案双向同步DTO")
public class UserEmployeeSyncDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("系统用户ID")
    private Long userId;

    @ApiModelProperty("账号ID")
    private Long accountId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("自动建档的主部门ID")
    private Long deptId;

    @ApiModelProperty("自动建档的岗位ID")
    private Long postId;

    @ApiModelProperty("姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String englishName;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("入职时间")
    private Date hireDate;

    @ApiModelProperty("工作电话")
    private String workPhone;

    @ApiModelProperty("工作邮箱")
    private String workEmail;

    @ApiModelProperty("联系电话")
    private String accountPhone;

    @ApiModelProperty("联系邮箱")
    private String accountEmail;

    @ApiModelProperty("性别")
    private String gender;

    @ApiModelProperty("证件号码")
    private String idNo;

    @ApiModelProperty("变更字段")
    private Set<String> changedFields;

    @ApiModelProperty("同步来源")
    private String syncSource;
}
