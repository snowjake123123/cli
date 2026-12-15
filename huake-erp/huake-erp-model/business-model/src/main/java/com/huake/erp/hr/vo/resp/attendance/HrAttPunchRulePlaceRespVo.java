package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * APP 个人考勤规则地点。
 *
 * @author lwk
 * @since 2026-09-24
 */
@Getter
@Setter
@ApiModel("APP个人考勤规则地点")
public class HrAttPunchRulePlaceRespVo {

    /**
     * 地点名称。
     */
    @ApiModelProperty("地点名称")
    private String placeName;

    /**
     * 考勤详细地址。
     */
    @ApiModelProperty("考勤详细地址")
    private String address;

    /**
     * 本考勤组地点有效范围，单位米。
     */
    @ApiModelProperty("有效范围（米）")
    private Integer validRangeMeter;
}
