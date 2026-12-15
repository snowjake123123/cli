package com.huake.erp.user.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 钉钉通讯录同步结果
 *
 * @author lwk
 * @since 2026-08-03
 */
@Getter
@Setter
public class SysDingTalkSyncResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long tenantId;

    private Long orgId;

    private Long dingOrgId;

    private Integer status;

    private Integer departmentCount;

    private Integer memberCount;

    private Integer relationCount;

    private String errorMessage;
}
