package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤调整提交结果，不执行整页详情查询。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤调整提交结果，不执行整页详情查询")
public class HrAttRecordAdjustRespVo {

    /**
     * 已保存的人员日结果ID。
     */
    @ApiModelProperty("已保存的人员日结果ID")
    private Long resultId;

    /**
     * 保存后的人员日CAS版本。
     */
    @ApiModelProperty("保存后的人员日CAS版本")
    private Integer version;
}
