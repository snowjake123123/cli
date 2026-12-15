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
 * 钉钉用户绑定表
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@TableName(value = "sys_dingtalk_user_binding")
public class SysDingTalkUserBinding implements Serializable {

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

    @TableField(value = "ding_org_id")
    @ApiModelProperty("钉钉组织绑定ID")
    private Long dingOrgId;

    @TableField(value = "member_id")
    @ApiModelProperty("钉钉成员快照ID")
    private Long memberId;

    @TableField(value = "ding_user_id")
    @ApiModelProperty("钉钉企业内成员userId快照")
    private String dingUserId;

    @TableField(value = "union_id")
    @ApiModelProperty("unionId快照")
    private String unionId;

    @TableField(value = "account_id")
    @ApiModelProperty("当前绑定久火账号ID；解绑后置空")
    private Long accountId;

    @TableField(value = "user_id")
    @ApiModelProperty("当前绑定久火组织用户ID；解绑后置空")
    private Long userId;

    @TableField(value = "binding_source")
    @ApiModelProperty("绑定来源：1管理员手工 2自动匹配")
    private Integer bindingSource;

    @TableField(value = "bind_by")
    @ApiModelProperty("绑定操作人")
    private Long bindBy;

    @TableField(value = "bind_time")
    @ApiModelProperty("绑定时间")
    private Date bindTime;

    @TableField(value = "unbind_by")
    @ApiModelProperty("解绑操作人")
    private Long unbindBy;

    @TableField(value = "unbind_time")
    @ApiModelProperty("解绑时间")
    private Date unbindTime;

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
