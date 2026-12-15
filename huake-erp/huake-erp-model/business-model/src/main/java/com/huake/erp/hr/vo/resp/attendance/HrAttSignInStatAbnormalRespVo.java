package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 最近异常摘要，不包含定位和附件。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
public class HrAttSignInStatAbnormalRespVo {
    @ApiModelProperty("签到记录ID")
    private Long id;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签到时间，UTC+8")
    private Date signInTime;
    @ApiModelProperty("签到人ID")
    private Long userId;
    @ApiModelProperty("签到人名称快照")
    private String userName;
    @ApiModelProperty("对象类型")
    private Integer objectType;
    @ApiModelProperty("对象ID")
    private Long objectId;
    @ApiModelProperty("对象名称快照")
    private String objectName;
    @JsonIgnore
    @ApiModelProperty(value = "库中原因名称，仅用于转换编码", hidden = true)
    private String abnormalReason;
    @ApiModelProperty("异常原因枚举编码：1拜访地点偏差 2签到与签退位置偏差 3持续时长过短 4未签退，前端国际化")
    private List<Integer> abnormalReasons;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("业务终结时间：签退时间，无签退则为截止时间；历史缺失可为null")
    private Date finalTime;
}
