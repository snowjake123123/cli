package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 创建并绑定企业微信自建应用响应。
 *
 * <p>回调材料需通过回调配置查询接口获取，常规创建及详情接口均不回显。</p>
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
public class CorpAppCreateBindRespVo {
    /**
     * 本次接入方式：NEW_CORP_APP新建、REBIND_EXISTING_CORP_APP重绑既有应用、
     * SWITCH_CORP切换企微组织。
     */
    @ApiModelProperty("本次接入方式：NEW_CORP_APP新建、REBIND_EXISTING_CORP_APP重绑既有应用、SWITCH_CORP切换企微组织")
    private String bindMode;
    /**
     * 企微应用配置ID。
     */
    @ApiModelProperty("企微应用配置ID")
    private Long corpAppId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty("ERP组织与企微组织绑定ID")
    private Long orgBindId;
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
     * 组织绑定状态：0待回调验证、1已绑定、2连接异常、3已解绑。
     */
    @ApiModelProperty("组织绑定状态：0待回调验证、1已绑定、2连接异常、3已解绑")
    private Integer bindStatus;
    /**
     * 回调状态：0未配置、1待验证、2已验证、3验证失败。
     */
    @ApiModelProperty("回调状态：0未配置、1待验证、2已验证、3验证失败")
    private Integer callbackStatus;
    /**
     * 企微数据回调URL。
     */
    @ApiModelProperty("企微数据回调URL")
    private String callbackUrl;
    /**
     * 企微回调校验Token，仅在本响应返回。
     */
    @ApiModelProperty("企微回调Token")
    private String callbackToken;
    /**
     * 企微回调加解密EncodingAESKey，仅在本响应返回。
     */
    @ApiModelProperty("企微回调EncodingAESKey")
    private String encodingAesKey;
}
