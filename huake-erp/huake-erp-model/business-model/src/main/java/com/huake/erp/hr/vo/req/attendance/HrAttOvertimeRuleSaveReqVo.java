package com.huake.erp.hr.vo.req.attendance;

import java.math.BigDecimal;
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
import java.util.List;

/**
 * 加班规则保存请求（新增/修改共用，按 InsertGroup/UpdateGroup 分组校验）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班规则保存请求")
public class HrAttOvertimeRuleSaveReqVo {

    @Null(groups = InsertGroup.class, message = "{Null.HrAttOvertimeRuleSaveReqVo.id}")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.HrAttOvertimeRuleSaveReqVo.id}")
    @ApiModelProperty("主键ID（修改时必填，新增不传）")
    private Long id;

    @NotNull(groups = UpdateGroup.class, message = "{NotNull.HrAttOvertimeRuleSaveReqVo.versionNo}")
    @ApiModelProperty("版本号（打开页面时回显、修改时回传，并发 CAS 防覆盖凭据；新增不传）")
    private Integer versionNo;

    @NotBlank(message = "{NotBlank.HrAttOvertimeRuleSaveReqVo.ruleName}")
    @Size(min = 1, max = 30, message = "{Size.HrAttOvertimeRuleSaveReqVo.ruleName}")
    @ApiModelProperty("规则名称，1~30字，组织内唯一")
    private String ruleName;

    @NotNull(message = "{NotNull.HrAttOvertimeRuleSaveReqVo.ownerUserId}")
    @ApiModelProperty("负责人用户ID")
    private Long ownerUserId;

    @ApiModelProperty("可提交最早时间：1不限制 2最早需在加班开始前N天内")
    private Integer applyEarliestType;

    @ApiModelProperty("最早提交天数N，0~365")
    private Integer applyEarliestDays;

    @ApiModelProperty("可提交最晚时间：1不限制 2最晚需在开始前N天前 3最晚需在结束后N天内")
    private Integer applyLatestType;

    @ApiModelProperty("最晚提交天数N，0~365")
    private Integer applyLatestDays;

    @ApiModelProperty("开始日期与结束日期最多相差天数，0~31")
    private Integer maxSpanDays;

    @ApiModelProperty("开始时间与结束时间最多相差（小时），0.5~168，步长 0.5，默认 24")
    private BigDecimal maxSpanHours;

    @ApiModelProperty("是否全公司默认规则：1是 2否；自定义规则传2，默认规则修改时忽略")
    private Integer isDefault;

    // ---------- 子表明细 ----------

    @Valid
    @ApiModelProperty("适用范围列表（默认规则固定全公司，忽略此字段）")
    private List<HrAttOvertimeScopeReqVo> scopes;

    @Valid
    @Size(min = 3, max = 3, message = "{Size.HrAttOvertimeRuleSaveReqVo.dateRules}")
    @ApiModelProperty("日期类型规则列表（工作日/休息日/节假日各一条）")
    private List<HrAttOvertimeDateRuleReqVo> dateRules;

    @Valid
    @ApiModelProperty("额度规则列表（最多三条：日/周/月，同周期不重复）")
    private List<HrAttOvertimeQuotaReqVo> quotas;
}
