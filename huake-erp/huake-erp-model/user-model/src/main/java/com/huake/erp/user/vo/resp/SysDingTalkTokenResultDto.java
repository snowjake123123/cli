package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 钉钉企业AccessToken结果
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@ToString
public class SysDingTalkTokenResultDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 企业AccessToken
     */
    private String accessToken;

    /**
     * 有效期(秒)
     */
    private Integer expireIn;
}
