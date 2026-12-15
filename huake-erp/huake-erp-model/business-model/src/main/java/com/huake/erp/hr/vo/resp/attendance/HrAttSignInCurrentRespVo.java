package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * APP 工作签到进行中记录响应（签退页数据源，只读）。
 *
 * <p>data 为空表示当前没有可签退的进行中签到（含已过签退截止时间的记录，
 * 过期关单由定时任务负责，本接口不改数据）。</p>
 *
 * @author lwk
 * @since 2026-09-28
 */
@Getter
@Setter
@ApiModel("APP工作签到进行中记录")
public class HrAttSignInCurrentRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("签到记录ID（后续签退/详情凭据）")
    private Long signInId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签到时间")
    private Date signInTime;

    @ApiModelProperty("签到地址名称（不含坐标）")
    private String signInAddress;

    @ApiModelProperty("签到定位精度，单位米")
    private BigDecimal signInAccuracy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("签退截止时间，签到时设置关闭则为空（表示不限时）")
    private Date signOutDeadline;

    @ApiModelProperty("持续时长（分钟，实时计算）")
    private Integer durationMinutes;

    @ApiModelProperty("持续时长文案：'X 小时 Y 分'（实时计算）")
    private String durationText;

    @ApiModelProperty("状态：恒为1签到中")
    private Integer status;

    @ApiModelProperty("拜访对象类型：58客户档案 59供货商 60承运商 61服务商 82线索")
    private Integer objectType;

    @ApiModelProperty("拜访对象ID")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;

    /**
     * 原选择分页的当前可用性：0可选、1不可选、null未绑定对象；沿用原缓存及ES时效。
     */
    @ApiModelProperty("原拜访对象当前是否不可用：0可选 1不可选，未绑定为null；不等同于已删除")
    private Integer objectInvalidFlag;

    @ApiModelProperty("拜访地点校验结果：1符合 2偏差 3不适用")
    private Integer locationResult;

    @ApiModelProperty("关联外出申请ID，未关联为空")
    private Long outApplyId;

    @ApiModelProperty("关联外出申请单号快照")
    private String outApplyBillCode;

    @ApiModelProperty("关联拜访行ID，未关联为空")
    private Long outTravelRowId;

    @ApiModelProperty("关联拜访行地点名称快照")
    private String visitPlaceName;

    @ApiModelProperty("关联拜访行详细地址快照")
    private String visitAddress;

    @ApiModelProperty("签到照片URL列表")
    private List<String> signInPhotoUrls;

    // ---------- 签到时固化的设置快照（决定签退页控件） ----------

    @ApiModelProperty("要求填写跟进记录：0否 1是（决定按钮文案：签退 / 签退并写跟进）")
    private Integer requireFollowUpFlag;

    @ApiModelProperty("要求上传图片：0否 1是")
    private Integer requireImageFlag;

    @ApiModelProperty("图片上传时间：1仅签到 2仅签退 3签到签退都上传")
    private Integer imageUploadTiming;

    @ApiModelProperty("图片上传方式：1只能拍照 2拍照或相册上传")
    private Integer imageUploadType;
}
