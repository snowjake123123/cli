package com.huake.erp.user.vo.resp;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录后获取当前用户信息响应实体类，仅限于登录时返回用户信息使用，其余使用请自行创建对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-29
 */
@Getter
@Setter
@ToString
@ApiModel("登录后获取当前用户信息响应实体类")
public class OriginalUserInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3731383165344601251L;

    @ApiModelProperty("账号ID")
    private Long accountId;

    @ApiModelProperty("登录手机号")
    private String accountPhone;

    @ApiModelProperty("登录邮箱")
    private String accountEmail;

    @ApiModelProperty("密码")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("头像路径")
    private String userAvatarPath;

    @ApiModelProperty("用户昵称")
    private String realName;

}
