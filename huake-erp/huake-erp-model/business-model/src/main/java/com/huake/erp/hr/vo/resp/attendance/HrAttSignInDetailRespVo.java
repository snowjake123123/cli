package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 行政考勤-工作签到记录详情响应（GET /sign-in/{id}/history）。
 *
 * <p>按 PRD §3.2 顺序：签到人/部门/状态/拜访时长/异常原因 → 签到时间地点照片 →
 * 签退时间地点照片 → 拜访对象/类型/地点/跟进 → 关联外出申请。
 * 精确经纬度、原图走独立敏感信息权限（暂不返回坐标，照片仅返回脱敏 URL 由前端按权限申请）。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("行政考勤-工作签到记录详情响应")
public class HrAttSignInDetailRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    // ---------- 基础 ----------
    @ApiModelProperty("签到记录ID")
    private Long id;

    @ApiModelProperty("员工姓名（业务发生时快照）")
    private String userName;

    @ApiModelProperty("部门名称快照")
    private String deptName;

    @ApiModelProperty("状态：1签到中 2正常 3异常")
    private Integer status;

    @ApiModelProperty("拜访时长文案：'X 小时 Y 分' 或 '进行中'")
    private String durationText;

    @ApiModelProperty("异常原因原文（多个用逗号分隔）")
    private String abnormalReason;

    // ---------- 签到 ----------
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签到时间")
    private Date signInTime;

    @ApiModelProperty("签到地址名称（脱敏，不含坐标）")
    private String signInAddress;

    @ApiModelProperty("签到照片URL列表")
    private List<String> signInPhotoUrls;

    // ---------- 签退 ----------
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签退时间，未签退为空")
    private Date signOutTime;

    @ApiModelProperty("签退地址名称（脱敏，未签退为空）")
    private String signOutAddress;

    @ApiModelProperty("签退照片URL列表（未签退为空）")
    private List<String> signOutPhotoUrls;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签退截止时间（签到中记录展示）")
    private Date signOutDeadline;

    // ---------- 拜访对象 ----------
    @ApiModelProperty("拜访对象类型：58客户档案 59供货商 60承运商 61服务商 82线索")
    private Integer objectType;

    @ApiModelProperty("拜访对象ID")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;

    /**
     * 读取已关联外出拜访行的地点名称或详细地址；未关联或行不存在时取签到地点，不自动匹配历史记录。
     */
    @ApiModelProperty("拜访地点：已关联拜访行的地点名称优先，其次详细地址；未关联或查不到时取签到地点")
    private String objectLocation;

    /**
     * 按当前查看人的原选择分页计算，覆盖旧固化标记，不修改历史对象名称快照。
     */
    @ApiModelProperty("原拜访对象当前是否不可用：0可选 1不可选，未绑定为null；沿用原缓存及ES时效")
    private Integer objectInvalidFlag;

    @ApiModelProperty("拜访地点校验结果：1确认 2偏差 3不适用")
    private Integer locationResult;

    // ---------- 跟进 ----------
    @ApiModelProperty("是否已填写跟进：0否 1是")
    private Integer followUpFlag;

    /**
     * 通用跟进只读取签到记录内容，不关联业务档案。
     */
    @ApiModelProperty("通用跟进：0否 1是")
    private Integer generalFollowUpFlag;

    /**
     * 所属联系记录表按拜访对象类型识别。
     */
    @ApiModelProperty("档案联系记录ID，通用跟进为空")
    private Long followUpRecordId;

    @ApiModelProperty("联系人id，对齐 bp_contact_record.contact_id")
    private Long contactId;

    @ApiModelProperty("联系人姓名，对齐 bp_contact_record.contact_name")
    private String contactName;

    @ApiModelProperty("联系方式类型ID，对齐 bp_contact_record.contact_type")
    private Long contactType;

    @ApiModelProperty("联系方式名称，对齐 bp_contact_record.contact_type_name")
    private String contactTypeName;

    @ApiModelProperty("跟进方式ID，对齐 bp_contact_record.follow_up_mode_id")
    private Long followUpModeId;

    @ApiModelProperty("跟进方式名称，对齐 bp_contact_record.follow_up_mode_name")
    private String followUpModeName;

    @ApiModelProperty("联系方向，对齐 bp_contact_record.is_into：1进 2出")
    private Integer isInto;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("跟进开始时间")
    private Date followUpStartTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("跟进结束时间")
    private Date followUpEndTime;

    @ApiModelProperty("跟进内容，对齐 bp_contact_record.content")
    private String content;

    @ApiModelProperty("跟进附件URL列表")
    private List<String> followUpPhotoUrls;

    // ---------- 关联外出申请 ----------
    @ApiModelProperty("关联外出申请ID")
    private Long outApplyId;

    /**
     * 签到记录已关联的外出申请拜访行ID，未关联时为空。
     */
    @ApiModelProperty("关联外出申请拜访行ID，对应out_travel_row_id，未关联时为空")
    private Long outTravelRowId;

    @ApiModelProperty("关联外出申请单号快照")
    private String outApplyBillCode;

    @ApiModelProperty("关联外出申请详情；未关联外出申请或申请已删除时为空")
    private HrAttSignInOutApplyRespVo outApply;
}
