package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 冲突组在冲突解决前后的范围数据（可解决时逐个冲突组返回）。
 */
@Getter
@Setter
@ApiModel("冲突组变更前后数据")
public class HrAttGroupScopeConflictAfterVo {

    @ApiModelProperty("考勤组ID")
    private Long groupId;

    @ApiModelProperty("考勤组名称")
    private String groupName;

    @ApiModelProperty("考勤组版本号（预览时点的快照，保存时回传用于校验该组是否已被他人修改）")
    private Integer versionNo;

    @ApiModelProperty("变更前的冲突组范围数据")
    private HrAttGroupScopeGroupRangeVo before;

    @ApiModelProperty("变更后的冲突组范围数据：差集为空时「需要打卡」置为「无」且范围为空，否则保留剩余声明")
    private HrAttGroupScopeGroupRangeVo after;
}
