package com.huake.erp.security.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录人机验证码图片响应（安全报告 P0-4 后续加固，方案二）。
 *
 * @author workbuddy
 * @since 2026-11-04
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginCaptchaVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 验证码会话 ID，登录时随 captchaCode 一起提交
     */
    private String captchaId;

    /**
     * 图片内容（data:image/png;base64,...）
     */
    private String image;
}
