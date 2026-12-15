package com.huake.erp.user.vo.resp;

import lombok.Data;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

// 第三方登录绑定参数VO
@Data
@Validated
public class ThirdLoginBindVo {
    @NotNull(message = "{NotNull.ThirdLoginBindVo.userId}")
    private Long userId;

    @NotNull(message = "{NotNull.ThirdLoginBindVo.loginType}")
    private Integer loginType;

    @NotBlank(message = "{NotBlank.ThirdLoginBindVo.identifier}")
    private String identifier;

    private String extraInfo; // 额外信息（如用户头像、昵称等）
}
