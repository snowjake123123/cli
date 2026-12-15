package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author xiaokang
 * @since 2022-12-26
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_user_post")
public class SysUserPost implements Serializable {

    @Serial
    private static final long serialVersionUID = -4967678551903200917L;

    @NotNull(message = "{NotNull.SysUserPost.userId}")
    @ApiModelProperty("用户的ID")
    private Long userId;

    @NotNull(message = "{NotNull.SysUserPost.postId}")
    @ApiModelProperty("岗位ID")
    private Long postId;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
