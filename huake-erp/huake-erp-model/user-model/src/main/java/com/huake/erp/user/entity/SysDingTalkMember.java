package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 钉钉成员快照表
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@TableName(value = "sys_dingtalk_member")
public class SysDingTalkMember {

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

    @TableField(value = "ding_user_id")
    @ApiModelProperty("钉钉企业内成员userId")
    private String dingUserId;

    @TableField(value = "union_id")
    @ApiModelProperty("当前应用unionId")
    private String unionId;

    @TableField(value = "member_name")
    @ApiModelProperty("成员姓名")
    private String memberName;

    @TableField(value = "title")
    @ApiModelProperty("职位")
    private String title;

    @TableField(value = "avatar_url")
    @ApiModelProperty("头像URL")
    private String avatarUrl;

    @TableField(value = "mobile")
    @ApiModelProperty("手机号")
    private String mobile;

    @TableField(value = "source_update_time")
    @ApiModelProperty("钉钉侧更新时间")
    private Date sourceUpdateTime;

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
