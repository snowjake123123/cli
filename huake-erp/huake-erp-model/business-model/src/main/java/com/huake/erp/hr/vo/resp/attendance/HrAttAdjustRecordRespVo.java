package com.huake.erp.hr.vo.resp.attendance;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤调整记录响应。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
public class HrAttAdjustRecordRespVo {
    private Long id;
    private String adjustCode;
    private String reason;
    private String beforeJson;
    private String afterJson;
    private Long operatorId;
    private String operatorName;
    private Date createTime;
}
