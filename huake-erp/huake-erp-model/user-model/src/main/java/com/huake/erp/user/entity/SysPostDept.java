package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 岗位-部门关联表
 *
 * @author xiaokang
 * @since 2023-12-19
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_post_dept")
public class SysPostDept implements Serializable {

    @Serial
    private static final long serialVersionUID = -6357317065506110758L;

    @ApiModelProperty("岗位ID")
    private Long postId;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
