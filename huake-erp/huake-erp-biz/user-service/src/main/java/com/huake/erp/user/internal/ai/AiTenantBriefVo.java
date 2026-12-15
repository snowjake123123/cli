package com.huake.erp.user.internal.ai;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.Date;

/**
 * 企业简要信息（AI 平台企业列表、月度赠送用）
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
public class AiTenantBriefVo {

    /**
     * 企业（租户）ID，按字符串序列化
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long tenantId;

    /**
     * 企业编码
     */
    private String tenantCode;

    /**
     * 企业名称
     */
    private String tenantName;

    /**
     * 1 正常；0 停用、已删除或已过期
     */
    private Integer status;

    /**
     * 到期时间（sys_tenant_expansion.expiration_time），可空
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date expireTime;

    /**
     * 管理后台「在线数量」（sys_tenant_expansion.online_num）。主服务没有任何代码按它限制登录，只是合同录入值
     */
    private Integer onlineNum;

    /**
     * 用户阈值（sys_tenant_expansion.user_thresholds），主服务新增用户时按它限制
     */
    private Integer userThresholds;
}
