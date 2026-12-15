package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.util.List;

/**
 * 考勤组人员范围冲突检测请求（保存前预览：本次两套范围是否与本组织其他考勤组冲突）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("考勤组人员范围冲突检测请求")
public class HrAttGroupScopeConflictReqVo {

    @ApiModelProperty("考勤组ID，修改时传入用于排除自身；新建时为空")
    private Long id;

    @ApiModelProperty("考勤组名称，1~20字，组织内唯一")
    private String groupName;

    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    @Valid
    @ApiModelProperty("需要打卡人员范围明细（自定义范围时非空）")
    private List<HrAttGroupScopeItemReqVo> needPunchScope;

    @Valid
    @ApiModelProperty("无需打卡人员范围明细（自定义范围时非空）")
    private List<HrAttGroupScopeItemReqVo> noPunchScope;
}
