package com.huake.erp.user.entity;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 系统内置角色菜单关联信息
 *
 * @author xiaokang
 * @since 2023-11-08
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
public class SysBuildInPostDept implements Serializable {

    @Serial
    private static final long serialVersionUID = 1442290306955734311L;

    private Long postId;

    private Long deptId;

}
