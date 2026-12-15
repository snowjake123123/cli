package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Null;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * 假期类型保存请求（新增/修改共用，按 InsertGroup/UpdateGroup 分组校验）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期类型保存请求")
public class HrAttLeaveTypeSaveReqVo {

    @Null(groups = InsertGroup.class, message = "{Null.HrAttLeaveTypeSaveReqVo.id}")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.HrAttLeaveTypeSaveReqVo.id}")
    @ApiModelProperty("主键ID（修改时必填，新增不传）")
    private Long id;

    @ApiModelProperty("版本号（打开页面时回显、修改时回传，并发 CAS 防覆盖凭据；新增不传）")
    private Integer versionNo;

    @NotBlank(message = "{NotBlank.HrAttLeaveTypeSaveReqVo.leaveName}")
    @Size(min = 1, max = 20, message = "{Size.HrAttLeaveTypeSaveReqVo.leaveName}")
    @ApiModelProperty("假期名称，1~20字，组织内唯一")
    private String leaveName;

    @NotNull(message = "{NotNull.HrAttLeaveTypeSaveReqVo.templateType}")
    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假，保存后不可修改")
    private Integer templateType;

    @NotNull(message = "{NotNull.HrAttLeaveTypeSaveReqVo.durationUnit}")
    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("请假单位换算关系，X 小时记为 1 天（小时），0.5~24，步长 0.5，默认 8")
    private BigDecimal unitHours;

    @NotNull(message = "{NotNull.HrAttLeaveTypeSaveReqVo.limitFlag}")
    @ApiModelProperty("是否限额：0否 1是；产假/产检假固定不限额，调休假固定限额")
    private Integer limitFlag;

    @ApiModelProperty("是否带薪：0否 1是")
    private Integer paidFlag;

    // ---------- 使用规则 ----------

    @ApiModelProperty("请假证明：1无需上传 2必须上传")
    private Integer proofRequired;

    @ApiModelProperty("计入请假的日期类型，逗号分隔：[1工作日 2休息日 3节假日]")
    private String countDateType;

    @ApiModelProperty("单次最小时长：1不限制 2固定额度；选择2固定额度时 minDuration 才能输入值")
    private Integer minDurationMode;

    @ApiModelProperty("单次请假最小时长（单位跟随 durationUnit）：天制0.5~30、小时制0.5步长；仅 minDurationMode=2 时有效")
    private BigDecimal minDuration;

    @ApiModelProperty("单次最大时长：1不限制 2固定额度；选择2固定额度时 maxDuration 才能输入值")
    private Integer maxDurationMode;

    @ApiModelProperty("单次请假最大时长（单位跟随 durationUnit），范围0.5~300，步长0.5；仅 maxDurationMode=2 时有效")
    private BigDecimal maxDuration;

    @ApiModelProperty("累计请假最大时长限制：0不限制 1限制")
    private Integer cumulativeLimitFlag;

    @ApiModelProperty("累计周期：1每年 2每月")
    private Integer cumulativePeriod;

    @ApiModelProperty("累计上限（天），1~300，单位固定天")
    private Integer cumulativeDays;

    @ApiModelProperty("提交申请时间限制：1不限制 2最晚在开始前N天 3最晚在结束后N天")
    private Integer submitLimitType;

    @ApiModelProperty("提交时限天数")
    private Integer submitLimitDays;

    @ApiModelProperty("资格限制：1在职即可申请 2入职满3个月 3转正后可申请")
    private Integer qualification;

    @ApiModelProperty("调休假有效期（月），1~12，仅调休假使用")
    private Integer compValidMonths;

    // ---------- 子表明细 ----------

    @Valid
    @ApiModelProperty("适用人员范围：1全部人员 2自定义范围，空按全部处理")
    private Integer scopeType;

    @ApiModelProperty("适用人员条件组列表（适用范围为自定义时必填）")
    private List<HrAttLeaveScopeGroupReqVo> scopeGroups;

    @Valid
    @ApiModelProperty("发放规则（仅普通假/年假限额时提供）")
    private HrAttLeaveGrantRuleReqVo grantRule;

    @ApiModelProperty("产假-基础产假天数（仅产假）")
    private Integer maternityBaseDays;

    @ApiModelProperty("产假-产前可休天数（仅产假）")
    private Integer maternityPreBirthDays;

    @ApiModelProperty("产假-未满4个月流产天数（仅产假）")
    private Integer maternityMiscLt4Days;

    @ApiModelProperty("产假-满4个月流产天数（仅产假）")
    private Integer maternityMiscGe4Days;

    @ApiModelProperty("产假-难产增加天数（仅产假）")
    private Integer maternityDystociaDays;

    @ApiModelProperty("产假-多胞胎每多一胎增加天数（仅产假）")
    private Integer maternityMultipleDays;

    @Valid
    @ApiModelProperty("产检假月份规则列表（仅产检假）")
    private List<HrAttLeavePrenatalRuleReqVo> prenatalRules;
}
