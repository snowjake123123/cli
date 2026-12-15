package com.huake.erp.user.internal.ai;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/**
 * 公司（组织）简要信息（AI 平台积分流水、调用记录显示公司名称用）
 *
 * @author ai
 * @since 2026-11-24
 */
@Data
public class AiOrgBriefVo {

    /**
     * 公司（组织）ID，按字符串序列化
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 公司名称
     */
    private String orgName;
}
