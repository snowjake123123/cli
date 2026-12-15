package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤确认列表概览。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmOverviewRespVo {
    @ApiModelProperty("确认人数")
    private Long confirmCount;
    @ApiModelProperty("已发送未确认人数")
    private Long unconfirmedCount;
    @ApiModelProperty("已确认人数")
    private Long confirmedCount;
    @ApiModelProperty("已撤回人数")
    private Long withdrawnCount;
}
