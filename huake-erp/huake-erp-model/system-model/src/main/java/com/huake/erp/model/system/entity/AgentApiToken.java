package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * AI Agent API 令牌实体
 *
 * <p>令牌绑定登录账号与生成时的租户，使用时由请求头指定组织。认证只用明文的 SHA-256 哈希；
 * 另存 AES-GCM 密文供所有者再次查看，默认查询不取该列，避免进入缓存。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "agent_api_token")
@ApiModel(value = "AgentApiToken", description = "AI Agent API令牌")
public class AgentApiToken extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("绑定的登录账号ID")
    private Long accountId;

    @ApiModelProperty("所属组织ID：令牌只能在该组织使用")
    private Long orgId;

    @ApiModelProperty("所属组织用户ID（账号在该组织下的用户）")
    private Long userId;

    @ApiModelProperty("令牌名称")
    private String tokenName;

    @ApiModelProperty("令牌明文前缀（展示用）")
    private String tokenPrefix;

    @ApiModelProperty("令牌SHA-256哈希")
    private String tokenHash;

    @ApiModelProperty("令牌密文（AES-GCM，仅用于所有者再次查看）")
    @TableField(select = false)
    private String tokenCipher;

    @ApiModelProperty("状态 1有效 0已吊销")
    private Integer status;

    @ApiModelProperty("过期时间（NULL=永不过期）")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date expireTime;

    @ApiModelProperty("最后使用时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastUsedTime;

    @ApiModelProperty("最后使用IP")
    private String lastUsedIp;

    @ApiModelProperty("最后使用组织ID")
    private Long lastUsedOrgId;

    @ApiModelProperty("吊销时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date revokedTime;
}
