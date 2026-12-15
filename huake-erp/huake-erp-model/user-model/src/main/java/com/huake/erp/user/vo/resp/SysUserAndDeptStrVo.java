package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-04-02
 */

@Getter
@Setter
@ToString
@ApiModel(value = "SysUserAndDeptStrVo")
public class SysUserAndDeptStrVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5414986094947977588L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String realName;

    @ApiModelProperty("用户英文名称")
    private String userEnName;

    @ApiModelProperty("部门名称")
    private String deptName;

}
