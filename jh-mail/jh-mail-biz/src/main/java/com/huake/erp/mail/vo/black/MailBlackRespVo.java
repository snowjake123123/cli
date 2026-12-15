package com.huake.erp.mail.vo.black;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 邮箱黑名单出参vo
 *
 * @author xiaokang
 * @since 2024-10-30
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "MailBlackRespVo", description = "邮箱黑名单出参vo")
public class MailBlackRespVo {

    @ApiModelProperty("邮箱地址")
    @NotNull(message = "{NotNull.MailBlackRespVo.mailAddress}")
    private String mailAddress;

    @ApiModelProperty("1-发件人 2-回复地址")
    @NotNull(message = "{NotNull.MailBlackRespVo.fromType}")
    private Integer fromType = 1;

    @ApiModelProperty("是否黑名单")
    private Boolean isBlack;

    @ApiModelProperty("1-邮箱地址 2-邮箱尾缀")
    private Integer type = 1;

    public MailBlackRespVo(String mailAddress, Boolean isBlack, Integer type) {
        this.mailAddress = mailAddress;
        this.isBlack = isBlack;
        this.type = type;
    }
}
