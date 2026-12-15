package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 第三方登录关联表
 *
 * @author snow
 * @since 2025-08-05
 */
@Setter
@Getter
@TableName(value = "sys_user_third_login")
public class SysUserThirdLogin extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField(value = "account_id")
    @ApiModelProperty("关联的系统账号ID")
    private Long accountId;
    // 新增字段：第三方登录类型（1-微信，2-QQ，3-钉钉等）
    @TableField(value = "login_type")
    @ApiModelProperty("第三方登录类型（1-微信，2-QQ，3-钉钉）")
    private Integer loginType;

    // 新增字段：第三方账号唯一标识（如微信openid、QQ openid等）
    @TableField(value = "identifier")
    @ApiModelProperty("第三方账号标识（如openid、unionid）")
    private String identifier;

    @TableField(value = "extra_info")
    @ApiModelProperty("额外信息（如用户头像、昵称等JSON字符串）")
    private String extraInfo;

    @TableField(value = "create_time")
    @ApiModelProperty("绑定时间")
    private Date createTime;

    @TableField(value = "update_time")
    @ApiModelProperty("更新时间")
    private Date updateTime;
}
