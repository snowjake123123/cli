package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPlaceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWifiRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * APP 打卡页上下文：内核上下文 + 地点、Wi-Fi、可用方式与外勤开关。
 *
 * @author lwk
 * @since 2026-09-23
 */
@Getter
@Setter
@ApiModel("打卡页上下文")
public class HrAttPunchPageContext extends HrAttPunchDayContext {

    @ApiModelProperty("考勤地点引用列表")
    private List<HrAttGroupPlaceRespVo> places;

    @ApiModelProperty("考勤 Wi-Fi 引用列表")
    private List<HrAttGroupWifiRespVo> wifis;

    @ApiModelProperty("可用打卡方式：1定位 2Wi-Fi 5外勤")
    private List<Integer> availableMethods;
}
