package com.huake.erp.security.core;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.security.property.HuakeRedisProperties;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 访问token
 *
 * @author Liuzy
 * @since 2023-06-28
 */
@Getter
@Setter
@ToString
public class JhOAuth2AccessToken implements Serializable {


    @Serial
    private static final long serialVersionUID = -4485924753998422937L;

    private String token;

    private Long issuedAt;

    private Long expiresAt;

    private Long accountId;

    private Long userId;

    private static Long timeToLive = 3600L;


    static {
        HuakeRedisProperties property = SpringUtil.getBean(HuakeRedisProperties.class);
        if (ObjectUtil.isNotNull(property)) {
            timeToLive = property.getAccessTokenTimeToLive();
        }
    }

    public JhOAuth2AccessToken() {
    }

    public JhOAuth2AccessToken(String tokenValue, Long accountId, Long userId) {
        this.token = tokenValue;
        this.accountId = accountId;
        this.userId = userId;
        Date date = new Date();
        issuedAt = date.getTime();
        this.expiresAt = issuedAt + timeToLive;
    }


}
