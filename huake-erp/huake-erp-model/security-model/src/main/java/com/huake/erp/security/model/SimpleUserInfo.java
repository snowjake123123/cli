package com.huake.erp.security.model;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 轻量级用户信息，
 *
 * @author 杨海生
 * @since 2026年1月4日
 */
@Getter
@Setter
public class SimpleUserInfo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;
    private String realName;
    private String userNo;
    private Long originalUserId;
    private String originalRealName;
    private String originalUserNo;
    private Long originalAccountId;
    private Long originalOrgId;
    private Long orgId;
    private Long tenantId;
    private String lang;

    public static SimpleUserInfo from(SecurityUserInfo source) {
        if (source == null) {
            return null;
        }
        SimpleUserInfo info = new SimpleUserInfo();
        info.setUserId(source.getUserId());
        info.setRealName(source.getRealName());
        info.setUserNo(source.getUserNo());
        info.setOrgId(source.getOrgId());
        info.setTenantId(source.getTenantId());
        info.setLang(source.getLang());

        SecurityUserInfo original = source.getOriginalUser();
        if (original == null) {
            original = source;
        }
        info.setOriginalUserId(original.getUserId());
        info.setOriginalRealName(original.getRealName());
        info.setOriginalUserNo(original.getUserNo());
        info.setOriginalAccountId(original.getAccountId());
        info.setOriginalOrgId(original.getOrgId());
        return info;
    }
}
