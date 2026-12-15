package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 保存人员选择后供第三步核对的导入计划，不包含最终结果。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入第三步计划")
public class HrAttImportPreviewRespVo {
    /**
     * 待确认导入的批次ID。
     */
    @ApiModelProperty("待确认导入的批次ID")
    private Long batchId;

    /**
     * 文件解析出的来源行总数，单位：行。
     */
    @ApiModelProperty("来源行总数，单位：行")
    private Integer totalRows;

    /**
     * 日期、人员及逐行规则复核后的计划导入数，单位：行。
     */
    @ApiModelProperty("计划导入行数，不代表已经导入成功，单位：行")
    private Integer plannedRows;

    /**
     * 人工选择人员忽略的行数，不含日期忽略及无账号等自动忽略，单位：行。
     */
    @ApiModelProperty("人工人员忽略行数，不含日期或其他自动忽略，单位：行")
    private Integer personnelIgnoredRows;

    /**
     * 因组织原生日结果自动忽略的日期数，单位：天。
     */
    @ApiModelProperty("因久火日结果自动忽略的天数，单位：天")
    private Integer ignoredDayCount;

    /**
     * 命中阻断日期而整条忽略的来源行去重数，单位：行。
     */
    @ApiModelProperty("因久火日结果自动忽略的来源行数，单位：行")
    private Integer ignoredRowCount;

    /**
     * 排除解析异常后，整条通过日期规则的来源行覆盖日期并集，不保证人员及其他规则均通过，单位：天。
     */
    @ApiModelProperty("排除解析异常后日期规则允许导入的天数，单位：天")
    private Integer importableDayCount;

    /**
     * 排除解析异常后，整条通过日期规则的来源行去重数，不等于最终计划导入数，单位：行。
     */
    @ApiModelProperty("排除解析异常后日期规则允许导入的来源行数，不等于plannedRows，单位：行")
    private Integer importableRowCount;

    /**
     * 按上传顺序返回的来源附件摘要。
     */
    @ApiModelProperty("按上传顺序返回的来源附件摘要")
    private List<HrAttImportFileRespVo> files;
}
