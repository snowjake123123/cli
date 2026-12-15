package com.huake.erp.wecom.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 外部联系人同步产生的备注手机号和跟进关系统计。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@AllArgsConstructor
public class ExternalFollowSyncResult {

    /**
     * 去重后的前两个企微备注手机号。
     */
    private List<String> mobiles;

    /**
     * 本次成功同步的跟进关系数。
     */
    private int syncedFollowCount;
}
