package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 冲突检测预览时的考勤组版本快照。
 *
 * <p>前端从冲突检测响应里原样回传，保存时后端按 groupId 取该组最新行比对 version_no，
 * 不一致说明预览期间该组已被其他管理员修改，直接提示重新检测。</p>
 *
 * @author lwk
 * @since 2026-09-18
 */
@Getter
@Setter
@ApiModel("冲突考勤组版本快照")
public class HrAttGroupVersionSnapshotVo {

    @ApiModelProperty("考勤组行ID")
    private Long groupId;

    @ApiModelProperty("考勤组名称（仅用于冲突提示文案）")
    private String groupName;

    @ApiModelProperty("预览时点的版本号")
    private Integer versionNo;
}
