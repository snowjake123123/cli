package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 行政考勤假期类型。
 *
 * <p>单行就地更新：id 即假期类型身份ID，version_no 仅作为并发 CAS 防覆盖凭据（前端回传、
 * 保存时递增校验），不承担版本历史语义。模板类型保存后不可修改。表无 delete_flag，自声明全部字段。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_leave_type")
@ApiModel("行政考勤假期类型")
public class HrAttLeaveType implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 基本信息（参与操作日志 diff） ----------

    @FieldName("假期名称")
    @ApiModelProperty("假期名称，1~20字，组织内唯一")
    private String leaveName;

    @ApiModelProperty("适用人员范围：1全部人员 2自定义范围")
    private Integer scopeType;

    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假，保存后不可修改")
    private Integer templateType;

    @FieldName("请假时长单位")
    @HrAttLogValue(options = {"1=天", "2=半天", "3=小时"})
    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @FieldName("单位换算关系")
    @ApiModelProperty("请假单位换算关系，X 小时记为 1 天（小时），0.5~24，步长 0.5，默认 8")
    private BigDecimal unitHours;

    @FieldName("是否限额")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("是否限额：0否 1是；产假/产检假固定不限额，调休假固定限额")
    private Integer limitFlag;

    @FieldName("是否带薪")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("是否带薪：0否 1是，仅作记录不参与薪酬计算")
    private Integer paidFlag;

    @ApiModelProperty("状态：0启用 1停用（EnableDisableEnum）")
    private Integer status;

    // ---------- 使用规则（参与 diff） ----------

    @FieldName("请假证明")
    @HrAttLogValue(options = {"1=无需上传", "2=必须上传"})
    @ApiModelProperty("请假证明：1无需上传 2必须上传")
    private Integer proofRequired;

    @ApiModelProperty("计入请假的日期类型，逗号分隔：[1工作日 2休息日 3节假日]，至少一项")
    private String countDateType;

    @FieldName("单次最小时长模式")
    @HrAttLogValue(options = {"1=不限制", "2=固定额度"})
    @ApiModelProperty("单次最小时长：1不限制 2固定额度；选择2固定额度时 minDuration 才能输入值")
    private Integer minDurationMode;

    @FieldName("单次最小时长")
    @ApiModelProperty("单次请假最小时长（单位跟随 durationUnit）：天制0.5~30、小时制0.5步长；仅 minDurationMode=2 时有效")
    private BigDecimal minDuration;

    @FieldName("单次最大时长模式")
    @HrAttLogValue(options = {"1=不限制", "2=固定额度"})
    @ApiModelProperty("单次最大时长：1不限制 2固定额度；选择2固定额度时 maxDuration 才能输入值")
    private Integer maxDurationMode;

    @FieldName("单次最大时长")
    @ApiModelProperty("单次请假最大时长（单位跟随 durationUnit），范围0.5~300，步长0.5；仅 maxDurationMode=2 时有效")
    private BigDecimal maxDuration;

    @FieldName("累计时长限制")
    @HrAttLogValue(options = {"0=不限制", "1=限制"})
    @ApiModelProperty("累计请假最大时长限制：0不限制 1限制")
    private Integer cumulativeLimitFlag;

    @ApiModelProperty("累计周期：1每年 2每月")
    private Integer cumulativePeriod;

    @ApiModelProperty("累计上限（天），1~300，单位固定天")
    private Integer cumulativeDays;

    @FieldName("提交时限类型")
    @HrAttLogValue(options = {"1=不限制", "2=最晚在开始前{0}天", "3=最晚在结束后{0}天"},
            relatedFields = {"submitLimitDays"})
    @ApiModelProperty("提交申请时间限制：1不限制 2最晚在开始前N天 3最晚在结束后N天")
    private Integer submitLimitType;

    @ApiModelProperty("提交时限天数")
    private Integer submitLimitDays;

    @FieldName("资格限制")
    @HrAttLogValue(options = {"1=在职即可申请", "2=入职满3个月", "3=转正后可申请"})
    @ApiModelProperty("资格限制：1在职即可申请 2入职满3个月 3转正后可申请")
    private Integer qualification;

    @ApiModelProperty("产假-基础产假天数，非负整数")
    private Integer maternityBaseDays;

    @ApiModelProperty("产假-产前可休天数，非负整数")
    private Integer maternityPreBirthDays;

    @ApiModelProperty("产假-未满4个月流产天数，非负整数")
    private Integer maternityMiscLt4Days;

    @ApiModelProperty("产假-满4个月流产天数，非负整数")
    private Integer maternityMiscGe4Days;

    @ApiModelProperty("产假-难产增加天数，非负整数")
    private Integer maternityDystociaDays;

    @ApiModelProperty("产假-多胞胎每多一胎增加天数，非负整数")
    private Integer maternityMultipleDays;

    @ApiModelProperty("调休假有效期（月），1~12，仅调休假使用")
    private Integer compValidMonths;

    // ---------- 版本与系统字段 ----------

    @ApiModelProperty("版本号，并发 CAS 防覆盖凭据（前端回传、保存时递增校验，非业务版本语义）")
    private Integer versionNo;

    // ---------- 审计与隔离 ----------

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("修改人ID")
    private Long updateBy;

    @ApiModelProperty("修改时间")
    private Date updateTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
