package com.huake.erp.edm.vo;

import cn.hutool.extra.mail.MailAccount;
import com.huake.erp.mail.api.dto.MailBrandDto;
import com.huake.erp.mail.api.enums.MailSmtpSslEnum;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;


/**
 * EDM邮箱账号授权信息
 *
 * @author xiaokang
 * @since 2024-07-08
 */
@Getter
@Setter
@ToString
@ApiModel(value = "EdmMailAuthInfo", description = "EDM邮箱账号授权信息")
public class EdmMailAuthInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3046707760301204320L;

    @ApiModelProperty("收件人邮箱账号")
    @NotBlank(message = "{NotBlank.EdmMailAuthInfo.user}")
    private String user;

    @ApiModelProperty("邮箱账号密码或授权码")
    @NotBlank(message = "{NotBlank.EdmMailAuthInfo.authCode}")
    private String authCode;

    @ApiModelProperty("邮箱服务器地址")
    private String smtpHost;

    @ApiModelProperty("邮箱服务器端口号")
    private Integer smtpPort;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean starttlsEnable = false;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl;

   /* public static EdmMailAuthInfo convert(EdmMailAccount edmMailAccount, MailBrand mailBrand) {
        EdmMailAuthInfo authInfo = new EdmMailAuthInfo();
        authInfo.setUser(edmMailAccount.getAccountNo());
        authInfo.setAuthCode(edmMailAccount.getAccountPass());
        authInfo.setSmtpHost(mailBrand.getSmtpHost());
        authInfo.setSmtpPort(mailBrand.getSmtpPort());
        authInfo.setSmtpEnableSsl(mailBrand.getSmtpEnableSsl());
        if (MailSmtpSslEnum.SSL.getValue().equals(mailBrand.getSmtpSslType())) {
            authInfo.setSmtpEnableSsl(true);
        }
        if (MailSmtpSslEnum.STARTTLS.getValue().equals(mailBrand.getSmtpSslType())) {
            authInfo.setStarttlsEnable(true);
        }
        return authInfo;
    }*/

    public static MailAccount convert2MailAccount(EdmMailAccount edmMailAccount, MailBrandDto mailBrand) {
        MailAccount authInfo = new MailAccount();
        authInfo.setAuth(true);
        authInfo.setUser(edmMailAccount.getAccountNo());
        authInfo.setPass(edmMailAccount.getAccountPass());
        authInfo.setHost(mailBrand.getSmtpHost());
        authInfo.setPort(mailBrand.getSmtpPort());
        if (MailSmtpSslEnum.SSL.getValue().equals(mailBrand.getSmtpSslType())) {
            authInfo.setSslEnable(true);
        }
        if (MailSmtpSslEnum.STARTTLS.getValue().equals(mailBrand.getSmtpSslType())) {
            authInfo.setStarttlsEnable(true);
        }
        return authInfo;
    }

}
