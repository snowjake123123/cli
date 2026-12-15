package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤组范围数据VO：仅含范围相关字段，供冲突检测响应使用。
 */
@Getter
@Setter
@ApiModel("考勤组范围数据VO")
public class HrAttGroupScopeGroupRangeVo {

    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    @ApiModelProperty("需要打卡人员范围数据")
    private List<HrAttScopeData> punchScopeData;

    @ApiModelProperty("无需打卡人员范围数据")
    private List<HrAttScopeData> noPunchScopeData;
}
