package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 基础设置配置指引步骤（PRD《PRD-考勤管理-考勤设置-PC-v2.19.md》§3.1.3）。
 *
 * @author lwk
 * @since 2026-09-21
 */
@Getter
@Setter
@ApiModel("基础设置配置指引步骤")
public class HrAttOverviewGuideStepVo {

    @ApiModelProperty("步骤编号：1管理员 2班次 3考勤组 4假期 5加班 6节假日 7防作弊")
    private Integer step;

    @ApiModelProperty("步骤名称")
    private String name;

    @ApiModelProperty("是否已完成")
    private Boolean finished;
}
