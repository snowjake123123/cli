package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author xiaokang
 * @since 2023-02-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailUserMailFromVo")
public class MailUserMailFromVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -201000448993813326L;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("邮箱")
    private String fromAddress;

}
