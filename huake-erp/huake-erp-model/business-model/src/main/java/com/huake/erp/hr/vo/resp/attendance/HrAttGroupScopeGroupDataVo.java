package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤组数据VO：封装单个考勤组的完整范围数据。
 *
 * @author lwk
 * @since 2026-09-17
 */
@Getter
@Setter
@ApiModel("考勤组数据VO")
public class HrAttGroupScopeGroupDataVo {

    @ApiModelProperty("考勤组ID")
    private Long groupId;

    @ApiModelProperty("考勤组名称")
    private String groupName;

    @ApiModelProperty("考勤组版本号（预览时点的快照，保存时回传用于校验该组是否已被他人修改）")
    private Integer versionNo;

    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    @ApiModelProperty("需要打卡人员范围数据")
    private List<HrAttScopeData> punchScopeData;

    @ApiModelProperty("无需打卡人员范围数据")
    private List<HrAttScopeData> noPunchScopeData;
}