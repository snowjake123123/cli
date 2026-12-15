package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤确认凭证导出请求。
 *
 * @author sunxk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤确认凭证导出请求")
public class HrAttConfirmCertExportReqVo extends HrAttConfirmPageReqVo {

    @ApiModelProperty("所选凭证ID集合，取cert/page返回的id；单条传一个，批量传多个，不传或空集合导出当前筛选范围内的全部凭证")
    private List<Long> ids;
}
