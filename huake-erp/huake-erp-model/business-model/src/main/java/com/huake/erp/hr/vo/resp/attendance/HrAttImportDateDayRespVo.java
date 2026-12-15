package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 组织原生日结果阻断导入的一天及对应来源行数量。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入自动忽略日期明细")
public class HrAttImportDateDayRespVo {
    /**
     * 被阻断的业务日期，格式yyyy-MM-dd。
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @ApiModelProperty("被阻断的业务日期，格式yyyy-MM-dd")
    private LocalDate businessDate;

    /**
     * 当前组织该日原生或管理员日结果条数，包含预计算。
     */
    @ApiModelProperty("组织该日原生或管理员日结果条数，包含预计算，不是打卡次数")
    private Long nativeResultCount;

    /**
     * 本批命中该日而整条忽略的来源行数，跨日申请不能直接跨天累加。
     */
    @ApiModelProperty("命中该日的自动忽略来源行数；跨日申请按行ID去重")
    private Integer ignoredRowCount;
}
