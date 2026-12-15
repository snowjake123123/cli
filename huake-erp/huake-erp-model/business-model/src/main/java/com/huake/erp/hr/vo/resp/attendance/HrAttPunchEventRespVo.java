package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import java.util.Date;

/**
 * 考勤事件详情，只展示事实，不返回已退出的派生事件结果。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
public class HrAttPunchEventRespVo {
    private Long id;
    private Integer eventType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date eventTime;
    private Integer validStatus;
    private Integer invalidReasonType;
    private Integer method;
    private String locationName;
    private Integer source;
}
