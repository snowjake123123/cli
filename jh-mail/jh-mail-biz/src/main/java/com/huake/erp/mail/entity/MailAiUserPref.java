package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 邮件 AI 面板偏好（从 jh-ai 的 ai_user_pref 迁来，按企业 + 用户保存）
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
@Setter
@TableName("mail_ai_user_pref")
public class MailAiUserPref implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 企业（租户）ID
     */
    private Long tenantId;

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 偏好 JSON（MailAiPreferenceVo）
     */
    private String prefs;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;
}
