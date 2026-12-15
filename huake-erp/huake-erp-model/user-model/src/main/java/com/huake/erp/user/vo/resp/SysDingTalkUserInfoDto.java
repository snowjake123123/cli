package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 钉钉当前登录用户信息
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@ToString
public class SysDingTalkUserInfoDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钉钉unionId
     */
    private String unionId;

    /**
     * 钉钉企业corpId
     */
    private String userId;

    /**
     * 用户昵称
     */
    private String nick;

    /**
     * 钉钉openId
     */
    private String openId;
}
