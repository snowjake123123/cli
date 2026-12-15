package com.huake.erp.edm.service.umail;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * UMail任务发件参数
 *
 * @author 杨海生
 * @since 2026-04-01
 */
@Setter
@Getter
public class EdmUmailSendTaskParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * UMail send_domain 参数
     */
    private String sendDomain;

    /**
     * UMail send_account 参数
     */
    private String sendAccount;
}
