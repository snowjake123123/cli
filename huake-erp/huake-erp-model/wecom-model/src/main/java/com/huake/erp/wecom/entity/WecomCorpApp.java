package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 企微组织自建应用配置。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_corp_app")
@ApiModel("WecomCorpApp")
public class WecomCorpApp extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "corp_app_id", type = IdType.ASSIGN_ID)
    /** 企微应用配置主键。 */
    private Long corpAppId;
    /**
     * 企业微信CorpID，全系统唯一。
     */
    private String corpId;
    /**
     * 企微企业名称。
     */
    private String corpName;
    /**
     * 企微自建应用AgentId。
     */
    private Long agentId;
    /**
     * 企微自建应用名称。
     */
    private String agentName;
    /**
     * 已检测并启用的企微可信域名，不包含协议、端口和路径。
     */
    private String trustedDomain;
    /**
     * 企微应用Secret密文。
     */
    private String secretCiphertext;
    /**
     * 加密Secret所使用的密钥版本。
     */
    private String secretKeyVersion;
    /**
     * 无法猜测的回调URL路由标识。
     */
    private String callbackKey;
    /**
     * 企微回调Token密文。
     */
    private String callbackTokenCiphertext;
    /**
     * 企微回调EncodingAESKey密文。
     */
    private String callbackAesKeyCiphertext;
    /**
     * 回调状态：0未配置、1待验证、2已验证、3验证失败。
     */
    private Integer callbackStatus;
    /**
     * 应用状态：0待校验、1可用、2异常、3停用。
     */
    private Integer appStatus;
    /**
     * 自建应用权限及可见范围预检结果JSON。
     */
    private String capabilityJson;
    /**
     * 最近一次凭证校验时间。
     */
    private Date lastCheckTime;
    /**
     * 最近一次企微错误码。
     */
    private String lastErrorCode;
    /**
     * 最近一次企微错误描述。
     */
    private String lastErrorMessage;
}
