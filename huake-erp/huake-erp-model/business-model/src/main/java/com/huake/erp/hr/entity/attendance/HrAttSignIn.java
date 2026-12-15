package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.EditBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 行政考勤签到记录，包含签退、通用跟进及正式联系记录关联。
 *
 * <p>单一状态字段：签到中/正常/异常；异常原因固定四项枚举，逗号分隔；
 * 签退时读取组织当前签到设置。
 * 记录不进入 hr_att_operation_log（轨迹由记录本身承担）。</p>
 *
 * <p>表无 delete_flag，故自声明全部字段不继承 BaseModel。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@TableName("hr_att_sign_in")
@ApiModel("行政考勤签到记录")
public class HrAttSignIn implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 人员快照（业务发生时的固化值）））

    @ApiModelProperty("组织用户ID（业务主体锚点）")
    private Long userId;



    @ApiModelProperty("人员姓名快照")
    private String userName;

    @ApiModelProperty("部门ID快照")
    private Long deptId;

    @ApiModelProperty("部门名称快照")
    private String deptName;

    // ---------- 签到定位））

    @ApiModelProperty("签到时间（服务端时间）")
    private Date signInTime;

    @ApiModelProperty("签到地址名称")
    private String signInAddress;

    @ApiModelProperty("签到经度")
    private BigDecimal signInLongitude;

    @ApiModelProperty("签到纬度")
    private BigDecimal signInLatitude;

    @ApiModelProperty("签到定位精度（米）")
    private BigDecimal signInAccuracy;

    // ---------- 签退定位））

    @ApiModelProperty("签退时间，未签退为空")
    private Date signOutTime;

    @ApiModelProperty("签退地址名称")
    private String signOutAddress;

    @ApiModelProperty("签退经度")
    private BigDecimal signOutLongitude;

    @ApiModelProperty("签退纬度")
    private BigDecimal signOutLatitude;

    @ApiModelProperty("签退定位精度（米）")
    private BigDecimal signOutAccuracy;

    @ApiModelProperty("签退截止时间；进行中按最新设置计算，关闭时保存最终值")
    private Date signOutDeadline;

    @ApiModelProperty("持续时长（分钟），签退成功后计算")
    private Integer durationMinutes;

    // ---------- 状态与异常））

    @ApiModelProperty("状态：1签到中 2正常 3异常")
    private Integer status;

    @ApiModelProperty("异常原因，固定枚举：拜访地点偏差、签到与签退位置偏差、持续时长过短、未签退；多个用逗号分隔")
    private String abnormalReason;

    // ---------- 拜访对象））

    /**
     * 签到时固化的业务对象类型，使用系统业务单据编码，不使用旧的1至5顺序号。
     */
    @ApiModelProperty("拜访对象类型：58客户档案 59供货商 60承运商 61服务商 82线索")
    private Integer objectType;

    @ApiModelProperty("拜访对象ID，无对象为空")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;

    /**
     * 兼容保留的历史标记，不作为当前对象可用性或签退校验依据。
     */
    @ApiModelProperty("原对象历史失效标记：0否 1是；当前可用性由原选择分页查询计算")
    private Integer objectInvalidFlag;

    // ---------- 外出申请关联（可选）））

    @ApiModelProperty("关联外出申请ID，无申请为空")
    private Long outApplyId;

    @ApiModelProperty("关联外出申请单号快照")
    private String outApplyBillCode;

    @ApiModelProperty("关联外出申请拜访行ID，无拜访行或未关联申请为空")
    private Long outTravelRowId;

    @ApiModelProperty("拜访地点有效范围（米），取自签到设置 locationDeviationMeters（签到时固化快照）")
    private Integer visitLocationRange;

    @ApiModelProperty("拜访地点校验结果：1符合 2偏差 3不适用；完成签退时按当前设置判定")
    private Integer locationResult;

    // ---------- 跟进（要求跟进时填写，与签退原子提交）））

    @ApiModelProperty("是否已填写跟进：0否 1是")
    private Integer followUpFlag;

    /**
     * 通用跟进不绑定原拜访对象，原对象快照仍保留。
     */
    @ApiModelProperty("通用跟进：0否 1是")
    private Integer generalFollowUpFlag;

    /**
     * 正式联系记录ID，所属表按objectType识别；通用跟进为空。
     */
    @ApiModelProperty("档案联系记录ID")
    private Long followUpRecordId;

    @ApiModelProperty("仅无对象通用跟进内容；有档案跟进时为空")
    private String content;

    // ---------- 审计字段））

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改人ID", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;
}
