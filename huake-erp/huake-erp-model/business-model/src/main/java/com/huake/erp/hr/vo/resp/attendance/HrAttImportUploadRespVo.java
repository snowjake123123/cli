package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 上传解析完成后供第二步处理人员与日期的数据。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入第二步数据")
public class HrAttImportUploadRespVo {
    /**
     * 本次上传创建的批次ID，后续保存映射及确认导入使用此值。
     */
    @ApiModelProperty("本次上传创建的批次ID")
    private Long batchId;

    /**
     * 日期过滤后仍参与人员处理的外部人员数，含人工忽略，单位：人。
     */
    @ApiModelProperty("日期过滤后外部人员数，含人工忽略，单位：人")
    private Integer externalPersonnelCount;

    /**
     * 已匹配的人员数，单位：人。
     */
    @ApiModelProperty("已匹配的人员数，单位：人")
    private Integer matchedPersonnelCount;

    /**
     * 仍需选择匹配或忽略的人员数，单位：人。
     */
    @ApiModelProperty("待确认的人员数，单位：人")
    private Integer pendingPersonnelCount;

    /**
     * 已选择忽略的人员数，单位：人。
     */
    @ApiModelProperty("已选择忽略的人员数，单位：人")
    private Integer ignoredPersonnelCount;

    /**
     * 日期过滤后的完整人员映射列表，无分页。
     */
    @ApiModelProperty("日期过滤后的完整人员映射列表，无分页")
    private List<HrAttImportMappingRespVo> mappings;

    /**
     * 日期忽略数量及连续日期展开明细，与人员映射使用同一过滤结果。
     */
    @ApiModelProperty("组织日期自动忽略汇总及连续日期展开明细")
    private HrAttImportDateConflictRespVo dateConflicts;
}
