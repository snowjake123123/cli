package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信CorpAppRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class CorpAppRespVo {
    /**
     * 企微应用配置ID。
     */
    @ApiModelProperty("企微应用配置ID")
    private Long corpAppId;
    /**
     * 企业微信CorpID。
     */
    @ApiModelProperty("企业微信CorpID")
    private String corpId;
    /**
     * 企微企业名称。
     */
    @ApiModelProperty("企微企业名称")
    private String corpName;
    /**
     * 企业微信自建应用AgentId。
     */
    @ApiModelProperty("企业微信自建应用AgentId")
    private Long agentId;
    /**
     * 企微自建应用名称。
     */
    @ApiModelProperty("企微自建应用名称")
    private String agentName;
    /**
     * 已启用的企微可信域名。
     */
    @ApiModelProperty("已启用的企微可信域名")
    private String trustedDomain;
    /**
     * 当前应用生成企微回调和OAuth地址所使用的公网基础地址。
     */
    @ApiModelProperty("企微公网基础地址")
    private String publicBaseUrl;
    /**
     * 回调状态：0未配置、1待验证、2已验证、3验证失败。
     */
    @ApiModelProperty("回调状态：0未配置、1待验证、2已验证、3验证失败")
    private Integer callbackStatus;
    /**
     * 应用状态：0待校验、1可用、2异常、3停用。
     */
    @ApiModelProperty("应用状态：0待校验、1可用、2异常、3停用")
    private Integer appStatus;
    /**
     * 应用权限及可见范围预检结果JSON。
     */
    @ApiModelProperty("应用权限及可见范围预检结果JSON")
    private String capabilityJson;
    /**
     * 最近一次凭证校验时间。
     */
    @ApiModelProperty("最近一次凭证校验时间")
    private Date lastCheckTime;
    /**
     * 最近一次调用企微接口的错误码。
     */
    @ApiModelProperty("最近一次企微错误码")
    private String lastErrorCode;
    /**
     * 最近一次调用企微接口的错误描述。
     */
    @ApiModelProperty("最近一次企微错误描述")
    private String lastErrorMessage;
    /**
     * 配置创建时间。
     */
    @ApiModelProperty("创建时间")
    private Date createTime;
}
