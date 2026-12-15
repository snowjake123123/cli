package com.huake.erp.edm.service.umail;

import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * UMail域名校验结果
 *
 * @author 杨海生
 * @since 2026-04-02
 */
@Getter
@Setter
public class EdmUmailValidatedDomainResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 校验通过的域名列表
     */
    private List<EdmUmailDomain> validDomains;

    /**
     * 是否直接使用UMail默认域名发送
     */
    private Boolean useUmailDefaultDomain;

    public static EdmUmailValidatedDomainResult validDomains(List<EdmUmailDomain> validDomains) {
        EdmUmailValidatedDomainResult result = new EdmUmailValidatedDomainResult();
        result.setValidDomains(validDomains);
        result.setUseUmailDefaultDomain(Boolean.FALSE);
        return result;
    }

    public static EdmUmailValidatedDomainResult useUmailDefaultDomain() {
        EdmUmailValidatedDomainResult result = new EdmUmailValidatedDomainResult();
        result.setValidDomains(Collections.emptyList());
        result.setUseUmailDefaultDomain(Boolean.TRUE);
        return result;
    }
}
