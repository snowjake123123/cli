package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组人员范围明细响应。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组人员范围明细响应")
public class HrAttGroupScopeItemRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("对象类型：1部门 2人员")
    private Integer objectType;

    @ApiModelProperty("对象ID（部门ID或用户ID）")
    private Long objectId;
}
