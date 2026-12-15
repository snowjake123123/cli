package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

/**
 * 本批被阻断日期的汇总，单日不嵌套明细，连续多日支持展开。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入连续忽略日期组")
public class HrAttImportDateGroupRespVo {
    /**
     * 本组首日；与末日相同时直接显示该日期，不显示区间或展开控件。
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @ApiModelProperty("本组首日，格式yyyy-MM-dd；与末日相同时直接显示单个日期")
    private LocalDate startDate;

    /**
     * 本组末日，与首日相同表示单日。
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @ApiModelProperty("本组末日，格式yyyy-MM-dd")
    private LocalDate endDate;

    /**
     * 本组连续业务日期数，单位天。
     */
    @ApiModelProperty("本组日期数，单位天")
    private Integer dayCount;

    /**
     * 本组原生及管理员日结果合计条数。
     */
    @ApiModelProperty("本组久火日结果合计条数")
    private Long nativeResultCount;

    /**
     * 本组命中的来源行去重数，不能简单累加跨日申请的每日数量。
     */
    @ApiModelProperty("本组自动忽略的来源行去重数")
    private Integer ignoredRowCount;

    /**
     * 连续多日组的全部逐日明细，按日期升序；单日组为空集合，不显示展开控件。
     */
    @ApiModelProperty("多日组的全部逐日明细，按日期升序；单日组返回空集合")
    private List<HrAttImportDateDayRespVo> days;
}
