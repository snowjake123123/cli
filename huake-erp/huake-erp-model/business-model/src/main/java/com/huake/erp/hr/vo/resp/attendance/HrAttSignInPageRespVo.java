package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤-工作签到记录分页列表响应（POST /sign-in/page）。
 *
 * <p>列表字段严格按 PRD §3.1.2 顺序：不展示经纬度、不展示原图、不展示跟进详情；
 * 异常原因以原文 + 拆分名集合同时返回，便于前端按项展示。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("行政考勤-工作签到记录分页列表响应")
public class HrAttSignInPageRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("签到记录ID")
    private Long id;

    @ApiModelProperty("签到人（员工姓名快照）")
    private String userName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签到时间（默认倒序）")
    private Date signInTime;

    @ApiModelProperty("签到地点（地址名称，不展示经纬度）")
    private String signInAddress;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签退时间，未签退为空")
    private Date signOutTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签退截止时间；签到中记录用于判断「仍在窗口」显示去签退入口")
    private Date signOutDeadline;

    @ApiModelProperty("签退地点，未签退为空")
    private String signOutAddress;

    @ApiModelProperty("拜访对象ID")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;

    @ApiModelProperty("拜访对象类型：58客户档案 59供货商 60承运商 61服务商 82线索")
    private Integer objectType;

    @ApiModelProperty("持续时长（分钟），签退成功后计算")
    private Integer durationMinutes;

    @ApiModelProperty("拜访时长文案：'X 小时 Y 分' 或 '进行中'")
    private String durationText;

    @ApiModelProperty("关联外出申请ID")
    private Long outApplyId;

    @ApiModelProperty("关联外出申请单号快照")
    private String outApplyBillCode;

    @ApiModelProperty("状态：1签到中 2正常 3异常")
    private Integer status;

    @ApiModelProperty("异常原因原文（多个用逗号分隔）")
    private String abnormalReason;
}