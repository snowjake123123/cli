package com.huake.erp.fms.workbench.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

/**
 * 退税工作台月份查询参数（统计卡/业务进度/操作记录共用）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class WorkbenchMonthReqVo {

    @ApiModelProperty("月份，格式 yyyy-MM，默认当前自然月（北京时间），单据归属月份按出口日期所在自然月计")
    @NotBlank(message = "月份不能为空")
    private String month;
}
