package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤组人员范围冲突检测响应。
 *
 * <p>只比对「需要打卡」这一套范围：取库中同范围模式的其他有效考勤组，比对声明对象
 * （object_id + object_type）。本组含部门声明且与冲突组部门「部分相同」时不可解决，
 * 此时只返回一个冲突组的变更前数据；否则按差集算出变更后数据，返回全部可解决的冲突组。</p>
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("考勤组人员范围冲突检测响应")
public class HrAttGroupScopeConflictRespVo {

    @ApiModelProperty("是否存在冲突：false 表示可直接保存")
    private Boolean conflictFlag;

    @ApiModelProperty("冲突是否可解决：true-可自动解决 false-需人工干预")
    private Boolean conflictResolvable;

    @ApiModelProperty("冲突组变更前数据（仅冲突不可解决时返回，只返回一个冲突组）")
    private HrAttGroupScopeGroupDataVo conflictGroup;

    @ApiModelProperty("冲突组变更前后数据（仅冲突可解决时返回，含全部可解决的冲突组）")
    private List<HrAttGroupScopeConflictAfterVo> conflictAfterGroups;
}
