package com.huake.erp.wecom.dto;

import lombok.Data;

import java.util.Date;

/**
 * 企微离职员工账号禁用对账项。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class DepartedUserReconcileItem {

    /**
     * 企微内部员工ID。
     */
    private Long internalUserId;

    /**
     * 已手工匹配的ERP用户ID。
     */
    private Long sysUserId;

    /**
     * 企微成员离职时间；接口未返回时为空。
     */
    private Date quitTime;
}
