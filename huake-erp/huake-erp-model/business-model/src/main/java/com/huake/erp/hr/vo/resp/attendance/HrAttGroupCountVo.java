package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组有效人数在本次保存前后的变化（PRD 设置 335/336 影响预览）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("考勤组有效人数保存前后对比")
public class HrAttGroupCountVo {

    @ApiModelProperty("考勤组ID；为空表示本次保存的考勤组（新建）")
    private Long groupId;

    @ApiModelProperty("考勤组名称；新建组为空")
    private String groupName;

    @ApiModelProperty("保存前有效人数（按唯一归属去重）")
    private Integer beforeCount;

    @ApiModelProperty("确认后有效人数（按唯一归属去重）")
    private Integer afterCount;
}
