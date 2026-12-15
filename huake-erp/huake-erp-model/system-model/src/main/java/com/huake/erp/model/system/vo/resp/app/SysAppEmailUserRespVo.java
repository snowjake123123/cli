package com.huake.erp.model.system.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * app端邮件获取部门下员工信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-19
 */
@Getter
@Setter
@ToString
@ApiModel("app端邮件获取部门下员工信息响应实体类")
public class SysAppEmailUserRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 7985764211190807051L;

    @ApiModelProperty("用户id")
    private Long id;

    @ApiModelProperty("用户名称")
    private String name;

    @ApiModelProperty("用户邮箱")
    private String mail;

    @ApiModelProperty("用户英文名称")
    private String nickname;

    @ApiModelProperty("用户头像")
    private String userAvatarPath;

}
