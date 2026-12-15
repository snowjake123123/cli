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
import java.util.List;

/**
 * 班次保存请求（新增/修改共用，按 InsertGroup/UpdateGroup 分组校验）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次保存请求")
public class HrAttShiftSaveReqVo {

    @Null(groups = InsertGroup.class, message = "{Null.HrAttShiftSaveReqVo.id}")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.HrAttShiftSaveReqVo.id}")
    @ApiModelProperty("主键ID（修改时必填，新增不传）")
    private Long id;

    @ApiModelProperty("版本号（打开页面时回显、修改时回传，并发 CAS 防覆盖凭据；新增不传）")
    private Integer versionNo;

    @NotBlank(message = "{NotBlank.HrAttShiftSaveReqVo.shiftName}")
    @Size(min = 1, max = 64, message = "{Size.HrAttShiftSaveReqVo.shiftName}")
    @ApiModelProperty("班次名称，1~64字，组织内唯一")
    private String shiftName;

    @NotNull(message = "{NotNull.HrAttShiftSaveReqVo.dateType}")
    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    @NotNull(message = "{NotNull.HrAttShiftSaveReqVo.shiftType}")
    @ApiModelProperty("班次类型：1固定时间班次 2弹性时间班次")
    private Integer shiftType;

    @ApiModelProperty("设置工作时段内休息：0否 1是，前端联动休息时段子表")
    private Integer restInWorkFlag;

    @ApiModelProperty("晚走次日晚到：0否 1是，前端联动晚走晚到规则子表")
    private Integer lateStayFlag;

    @ApiModelProperty("启用严重迟到：0否 1是")
    private Integer severeLateFlag;

    @ApiModelProperty("严重迟到阈值（分钟），1~240")
    private Integer severeLateMinutes;

    @ApiModelProperty("启用旷工迟到：0否 1是")
    private Integer absentLateFlag;

    @ApiModelProperty("旷工迟到阈值（分钟），1~360")
    private Integer absentLateMinutes;

    @ApiModelProperty("弹性：上班最多可晚到（分钟），0~480，弹性班次专用")
    private Integer flexLateMinutes;

    @ApiModelProperty("弹性：下班最多可早走（分钟），0~480，弹性班次专用")
    private Integer flexEarlyMinutes;

    // ---------- 子表明细 ----------

    /**
     * 固定班次可配置 1 至 3 段，弹性班次只允许 1 段。
     */
    @Valid
    @NotNull(message = "{NotNull.HrAttShiftSaveReqVo.segments}")
    @Size(min = 1, max = 3, message = "{Size.HrAttShiftSaveReqVo.segments}")
    @ApiModelProperty("上下班时段列表（固定班次1～3段，弹性班次1段）")
    private List<@NotNull(message = "{NotNull.HrAttShiftSaveReqVo.segment}") HrAttShiftSegmentReqVo> segments;

    /**
     * 开启工作时段内休息时使用的明细。
     */
    @ApiModelProperty("休息时段列表（0~3段），开启工作时段内休息时生效")
    private List<HrAttShiftRestReqVo> rests;

    @Valid
    @ApiModelProperty("晚走次日晚到规则列表（0~5条）")
    private List<HrAttShiftLateArrivalReqVo> lateArrivals;
}
