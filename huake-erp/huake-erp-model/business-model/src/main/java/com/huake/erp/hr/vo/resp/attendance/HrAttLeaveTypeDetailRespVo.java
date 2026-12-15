package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 假期类型详情响应（含条件组、发放规则、产假项目、产检月份规则）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期类型详情响应")
public class HrAttLeaveTypeDetailRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("版本号（并发 CAS 防覆盖凭据，修改时回传）")
    private Integer versionNo;

    @FieldName("假期名称")
    @ApiModelProperty("假期名称")
    private String leaveName;

    @FieldName("假期模板类型")
    @HrAttLogValue(options = {"1=普通假", "2=年假", "3=产假", "4=产检假", "5=调休假"})
    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假")
    private Integer templateType;

    @FieldName("请假时长单位")
    @HrAttLogValue(options = {"1=天", "2=半天", "3=小时"})
    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @FieldName("请假单位换算关系（小时")
    @ApiModelProperty("请假单位换算关系（小时，X 小时记为 1 天）")
    @HrAttLogValue(unit = "小时")
    private BigDecimal unitHours;

    @FieldName("是否限额")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("是否限额：0否 1是")
    private Integer limitFlag;

    @FieldName("是否带薪")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("是否带薪：0否 1是")
    private Integer paidFlag;

    @FieldName("状态")
    @HrAttLogValue(options = {"0=启用", "1=停用"})
    @ApiModelProperty("状态：0启用 1停用")
    private Integer status;

    @FieldName("请假证明")
    @HrAttLogValue(options = {"1=无需上传", "2=必须上传"})
    @ApiModelProperty("请假证明：1无需上传 2必须上传")
    private Integer proofRequired;

    @FieldName("计入请假的日期类型")
    @HrAttLogValue(options = {"1=工作日", "2=休息日", "3=节假日"}, collection = true)
    @ApiModelProperty("计入请假的日期类型，逗号分隔")
    private String countDateType;

    @FieldName("单次最小时长")
    @HrAttLogValue(options = {"1=不限制", "2=固定额度"})
    @ApiModelProperty("单次最小时长：1不限制 2固定额度；选择2固定额度时 minDuration 才能输入值")
    private Integer minDurationMode;

    @FieldName("单次请假最小时长（单位跟随 durationUnit）：天制0.5~30、小时制0.5步长")
    @HrAttLogValue(unitField = "durationUnit")
    @ApiModelProperty("单次请假最小时长（单位跟随 durationUnit）：天制0.5~30、小时制0.5步长；仅 minDurationMode=2 时有效")
    private BigDecimal minDuration;

    @FieldName("单次最大时长")
    @HrAttLogValue(options = {"1=不限制", "2=固定额度"})
    @ApiModelProperty("单次最大时长：1不限制 2固定额度；选择2固定额度时 maxDuration 才能输入值")
    private Integer maxDurationMode;

    @FieldName("单次请假最大时长（单位跟随 durationUnit）")
    @HrAttLogValue(unitField = "durationUnit")
    @ApiModelProperty("单次请假最大时长（单位跟随 durationUnit），范围0.5~300，步长0.5；仅 maxDurationMode=2 时有效")
    private BigDecimal maxDuration;

    @FieldName("累计请假最大时长限制")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("累计请假最大时长限制：0不限制 1限制")
    private Integer cumulativeLimitFlag;

    @FieldName("累计周期")
    @HrAttLogValue(options = {"1=每年", "2=每月"})
    @ApiModelProperty("累计周期：1每年 2每月")
    private Integer cumulativePeriod;

    @FieldName("累计上限（天）")
    @ApiModelProperty("累计上限（天），1~300，单位固定天")
    @HrAttLogValue(unit = "天")
    private Integer cumulativeDays;

    @FieldName("提交申请时间限制")
    @HrAttLogValue(options = {"1=不限制", "2=最晚在开始前N天", "3=最晚在结束后N天"})
    @ApiModelProperty("提交申请时间限制：1不限制 2最晚在开始前N天 3最晚在结束后N天")
    private Integer submitLimitType;

    @FieldName("提交时限天数")
    @ApiModelProperty("提交时限天数")
    @HrAttLogValue(unit = "天")
    private Integer submitLimitDays;

    @FieldName("资格限制")
    @HrAttLogValue(options = {"1=在职即可申请", "2=入职满3个月", "3=转正后可申请"})
    @ApiModelProperty("资格限制：1在职即可申请 2入职满3个月 3转正后可申请")
    private Integer qualification;

    @FieldName("调休假有效期（月）")
    @ApiModelProperty("调休假有效期（月）")
    @HrAttLogValue(unit = "月")
    private Integer compValidMonths;

    @FieldName("适用人员范围")
    @HrAttLogValue(options = {"1=全部人员", "2=自定义范围"})
    @ApiModelProperty("适用人员范围：1全部人员 2自定义范围")
    private Integer scopeType;

    @FieldName("适用人员条件组")
    @ApiModelProperty("适用人员条件组列表（适用范围为自定义时返回）")
    private List<HrAttLeaveScopeGroupRespVo> scopeGroups;

    @FieldName("发放规则")
    @ApiModelProperty("发放规则（仅限额普通假/年假返回）")
    private HrAttLeaveGrantRuleRespVo grantRule;

    @FieldName("产假-基础产假天数（仅产假返回）")
    @ApiModelProperty("产假-基础产假天数（仅产假返回）")
    @HrAttLogValue(unit = "天")
    private Integer maternityBaseDays;

    @FieldName("产假-产前可休天数（仅产假返回）")
    @ApiModelProperty("产假-产前可休天数（仅产假返回）")
    @HrAttLogValue(unit = "天")
    private Integer maternityPreBirthDays;

    @FieldName("产假-未满4个月流产天数（仅产假返回）")
    @ApiModelProperty("产假-未满4个月流产天数（仅产假返回）")
    @HrAttLogValue(unit = "天")
    private Integer maternityMiscLt4Days;

    @FieldName("产假-满4个月流产天数（仅产假返回）")
    @ApiModelProperty("产假-满4个月流产天数（仅产假返回）")
    @HrAttLogValue(unit = "天")
    private Integer maternityMiscGe4Days;

    @FieldName("产假-难产增加天数（仅产假返回）")
    @ApiModelProperty("产假-难产增加天数（仅产假返回）")
    @HrAttLogValue(unit = "天")
    private Integer maternityDystociaDays;

    @FieldName("产假-多胞胎每多一胎增加天数（仅产假返回）")
    @ApiModelProperty("产假-多胞胎每多一胎增加天数（仅产假返回）")
    @HrAttLogValue(unit = "天")
    private Integer maternityMultipleDays;

    @FieldName("产检假月份规则列表（仅产检假返回）")
    @ApiModelProperty("产检假月份规则列表（仅产检假返回）")
    private List<HrAttLeavePrenatalRuleRespVo> prenatalRules;

    /**
     * 适用人员条件组响应。
     */
    @Getter
    @Setter
    @ApiModel("假期适用人员条件组响应")
    public static class HrAttLeaveScopeGroupRespVo {
        @FieldName("条件组序号")
        @ApiModelProperty("条件组序号")
        private Integer groupNo;
        @FieldName("条件明细列表")
        @ApiModelProperty("条件明细列表")
        private List<HrAttLeaveScopeCondRespVo> conds;
    }

    /**
     * 条件明细响应。
     */
    @Getter
    @Setter
    @ApiModel("假期条件明细响应")
    public static class HrAttLeaveScopeCondRespVo {
        @FieldName("条件类型")
        @HrAttLogValue(options = {"1=部门", "2=人员", "3=角色", "4=性别"})
        @ApiModelProperty("条件类型：1部门 2人员 3角色 4性别")
        private Integer condType;
        @FieldName("条件值")
        @ApiModelProperty("条件值与名称列表（id=条件值ID，value=当前名称）")
        private List<DownListVo> values;
    }

    /**
     * 发放规则响应。
     */
    @Getter
    @Setter
    @ApiModel("假期发放规则响应")
    public static class HrAttLeaveGrantRuleRespVo {
        @FieldName("发放周期")
        @HrAttLogValue(options = {"1=年", "2=月"})
        @ApiModelProperty("发放周期：1年 2月")
        private Integer grantPeriod;
        @FieldName("周期开始时间")
        @HrAttLogValue(options = {"1=入职日期", "2=指定日期"})
        @ApiModelProperty("周期开始时间：1入职日期 2指定日期")
        private Integer periodStartType;
        @FieldName("指定日期的月份")
        @ApiModelProperty("指定日期的月份")
        @HrAttLogValue(unit = "月")
        private Integer periodStartMonth;
        @FieldName("指定日期的日")
        @ApiModelProperty("指定日期的日")
        @HrAttLogValue(unit = "日")
        private Integer periodStartDay;
        @FieldName("发放数量")
        @HrAttLogValue(options = {"1=固定额度", "2=按照司龄", "3=按照工龄"})
        @ApiModelProperty("发放数量：1固定额度 2按照司龄 3按照工龄")
        private Integer grantQtyType;
        @FieldName("固定额度（跟随假期时长单位显示值）")
        @HrAttLogValue(unitField = "durationUnit")
        @ApiModelProperty("固定额度（跟随假期时长单位显示值），0~9999，步长0.5")
        @BigDecimalCustomize(scale = 2)
        private BigDecimal fixedQty;
        @FieldName("取整规则")
        @HrAttLogValue(options = {"1=不取整", "2=向下取整", "3=向上取整", "4=四舍五入"})
        @ApiModelProperty("取整规则")
        private Integer roundMode;
        @FieldName("有效期")
        @HrAttLogValue(options = {"1=周期结束失效", "2=每年指定日期失效", "3=到期累计"})
        @ApiModelProperty("有效期：1周期结束失效 2每年指定日期失效 3到期累计")
        private Integer validType;
        @FieldName("周期结束后处理")
        @HrAttLogValue(options = {"1=到期立即失效", "2=余额延长后失效"})
        @ApiModelProperty("周期结束后处理")
        private Integer expireHandle;
        @FieldName("余额延长失效天数")
        @ApiModelProperty("余额延长失效天数")
        @HrAttLogValue(unit = "天")
        private Integer expireDelayDays;
        @FieldName("每年指定日期失效的月份")
        @ApiModelProperty("每年指定日期失效的月份")
        @HrAttLogValue(unit = "月")
        private Integer expireMonth;
        @FieldName("每年指定日期失效的日")
        @ApiModelProperty("每年指定日期失效的日")
        @HrAttLogValue(unit = "日")
        private Integer expireDay;
        @FieldName("累计上限开关")
        @HrAttLogValue(options = {"0=关闭", "1=开启"})
        @ApiModelProperty("累计上限开关")
        private Integer carryLimitFlag;
        @FieldName("累计上限（天）")
        @ApiModelProperty("累计上限（天），>0，单位固定天")
        @HrAttLogValue(unit = "天")
        private Integer carryLimitDays;
        @FieldName("新员工折算方式")
        @HrAttLogValue(options = {"1=全额发放", "2=按日折算"})
        @ApiModelProperty("新员工折算方式")
        private Integer newEmpGrantType;
        @FieldName("司龄/工龄阶梯列表")
        @ApiModelProperty("司龄/工龄阶梯列表")
        private List<HrAttLeaveGrantLadderRespVo> ladders;
    }

    /**
     * 阶梯响应。
     */
    @Getter
    @Setter
    @ApiModel("假期发放阶梯响应")
    public static class HrAttLeaveGrantLadderRespVo {
        @FieldName("区间起始年数")
        @ApiModelProperty("区间起始年数")
        @HrAttLogValue(unit = "年")
        private Integer minYears;
        @FieldName("区间结束年数")
        @ApiModelProperty("区间结束年数，空为「及以上」")
        @HrAttLogValue(unit = "年")
        private Integer maxYears;
        @FieldName("该区间发放数量（跟随假期时长单位显示值）")
        @HrAttLogValue(unitField = "durationUnit")
        @ApiModelProperty("该区间发放数量（跟随假期时长单位显示值），0~9999，步长0.5")
        private BigDecimal qty;
        @FieldName("排序号")
        @ApiModelProperty("排序号")
        private Integer sortNo;
    }

    /**
     * 产检假月份规则响应。
     */
    @Getter
    @Setter
    @ApiModel("产检假月份规则响应")
    public static class HrAttLeavePrenatalRuleRespVo {
        @FieldName("起始怀孕月份")
        @ApiModelProperty("起始怀孕月份（含）")
        @HrAttLogValue(unit = "月")
        private Integer fromMonth;
        @FieldName("结束怀孕月份")
        @ApiModelProperty("结束怀孕月份（不含），空为「及以上」")
        @HrAttLogValue(unit = "月")
        private Integer toMonth;
        @FieldName("可享天数")
        @ApiModelProperty("可享天数")
        @HrAttLogValue(unit = "天")
        private Integer entitledDays;
        @FieldName("计入产假天数")
        @ApiModelProperty("其中计入产假的天数")
        @HrAttLogValue(unit = "天")
        private Integer intoMaternityDays;
        @FieldName("排序号")
        @ApiModelProperty("排序号")
        private Integer sortNo;
    }
}
