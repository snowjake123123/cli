package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 钉钉部门信息
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@ToString
public class SysDingTalkDeptDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 部门名称
     */
    private String name;

    /**
     * 父部门ID
     */
    private Long parentId;
}
