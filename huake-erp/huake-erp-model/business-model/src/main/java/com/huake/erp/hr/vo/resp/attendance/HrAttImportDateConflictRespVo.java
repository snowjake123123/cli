package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 第二步组织日期自动忽略汇总，顶部只返回天数和行数。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入组织日期汇总")
public class HrAttImportDateConflictRespVo {
    /**
     * 文件实际涉及的去重业务日期数，不按最大最小日期推算。
     */
    @ApiModelProperty("文件实际涉及天数")
    private Integer fileDayCount;

    /**
     * 整条通过日期规则的来源行覆盖日期并集，不代表人员映射或每行校验已通过。
     */
    @ApiModelProperty("日期规则允许导入的天数，不保证所有来源行都可导入")
    private Integer importableDayCount;

    /**
     * 整条通过日期规则的来源行去重数，不代表最终计划导入行数。
     */
    @ApiModelProperty("日期规则允许导入的来源行数，不代表最终计划导入行数")
    private Integer importableRowCount;

    /**
     * 本批涉及且存在组织原生或管理员日结果的历史日期数。
     */
    @ApiModelProperty("因久火日结果自动忽略的天数")
    private Integer ignoredDayCount;

    /**
     * 命中久火日期而整条自动忽略的来源行去重数。
     */
    @ApiModelProperty("因久火日结果自动忽略的来源行数")
    private Integer ignoredRowCount;

    /**
     * 只按日期连续性合并的全部组，包含展开明细，不按人员或类型拆组。
     */
    @ApiModelProperty("连续忽略日期组，包含全部展开明细，无分页")
    private List<HrAttImportDateGroupRespVo> groups;
}
