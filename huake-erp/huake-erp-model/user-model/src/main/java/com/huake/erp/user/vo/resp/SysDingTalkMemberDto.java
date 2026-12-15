package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 钉钉成员信息
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@ToString
public class SysDingTalkMemberDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钉钉企业内成员userId
     */
    private String userId;

    /**
     * unionId
     */
    private String unionId;

    /**
     * 成员姓名
     */
    private String name;

    /**
     * 职位
     */
    private String title;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 头像URL
     */
    private String avatarUrl;

    /**
     * 是否激活
     */
    private Boolean active;

    /**
     * 是否管理员
     */
    private Boolean admin;

    /**
     * 所属部门ID列表
     */
    private List<Long> deptIdList;

    /**
     * 成员在部门中的排序
     */
    private List<Long> deptOrderList;
}
