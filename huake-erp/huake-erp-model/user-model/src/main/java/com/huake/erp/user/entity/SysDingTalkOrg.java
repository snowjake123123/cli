package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 钉钉组织绑定表
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@TableName(value = "sys_dingtalk_org")
public class SysDingTalkOrg implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField(value = "tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField(value = "org_id")
    @ApiModelProperty("久火组织ID")
    private Long orgId;

    @TableField(value = "client_id")
    @ApiModelProperty("钉钉应用Client ID")
    private String clientId;

    @TableField(value = "client_secret")
    @ApiModelProperty("钉钉应用Client Secret")
    private String clientSecret;

    @TableField(value = "ding_corp_id")
    @ApiModelProperty("钉钉企业CorpId")
    private String dingCorpId;

    @TableField(value = "ding_corp_name")
    @ApiModelProperty("钉钉企业名称")
    private String dingCorpName;

    @TableField(value = "bind_status")
    @ApiModelProperty("绑定状态：1未绑定 2待验证 3生效 4凭证失效 5手动解绑")
    private Integer bindStatus;

    @TableField(value = "last_sync_time")
    @ApiModelProperty("最近成功同步时间")
    private Date lastSyncTime;

    @TableField(value = "last_sync_status")
    @ApiModelProperty("最近同步状态")
    private Integer lastSyncStatus;

    @TableField(value = "last_sync_error_code")
    @ApiModelProperty("最近同步错误码")
    private String lastSyncErrorCode;

    @TableField(value = "last_sync_error_message")
    @ApiModelProperty("最近同步错误摘要")
    private String lastSyncErrorMessage;

    @TableField(value = "create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField(value = "create_time")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField(value = "update_by")
    @ApiModelProperty("更新人")
    private Long updateBy;

    @TableField(value = "update_time")
    @ApiModelProperty("更新时间")
    private Date updateTime;
}
