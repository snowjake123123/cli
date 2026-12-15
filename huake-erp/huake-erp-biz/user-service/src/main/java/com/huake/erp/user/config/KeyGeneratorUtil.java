package com.huake.erp.user.config;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;

import java.util.Objects;

/**
 * @author wangkai
 */
public class KeyGeneratorUtil {

    private static final String ORG_ABBR = "org_";

    private static final String SYSTEM_ABBR = "sys";

    public static String getOrg() {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        if (Objects.nonNull(currentUser) && Objects.nonNull(currentUser.getUserId())) {
            return ORG_ABBR + currentUser.getOrgId();
        }
        return SYSTEM_ABBR;
    }
}
