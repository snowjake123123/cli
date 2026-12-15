package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤班次。
 *
 * <p>仅持久化稳定身份、名称和保存CAS；规则属性为只读版本投影，不写回主档。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("hr_att_shift")
@ApiModel("行政考勤班次")
public class HrAttShift implements EditBase, Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    // ---------- 业务字段（参与操作日志 diff） ----------

    @FieldName("班次名称")
    @ApiModelProperty("班次名称，1~64字，组织内唯一")
    private String shiftName;

    @FieldName("日期类型")
    @HrAttLogValue(options = {"1=工作日", "2=休息日"})
    @ApiModelProperty("日期类型：1工作日 2休息日")
    @TableField(exist = false)
    private Integer dateType;

    @FieldName("班次类型")
    @HrAttLogValue(options = {"1=固定时间班次", "2=弹性时间班次"})
    @ApiModelProperty("班次类型：1固定时间班次 2弹性时间班次")
    @TableField(exist = false)
    private Integer shiftType;

    @FieldName("设置工作时段内休息")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("设置工作时段内休息：0否 1是，随主表回显供前端联动休息时段子表")
    @TableField(exist = false)
    private Integer restInWorkFlag;

    @FieldName("晚走次日晚到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("晚走次日晚到：0否 1是，随主表回显供前端联动晚走晚到规则子表")
    @TableField(exist = false)
    private Integer lateStayFlag;

    @FieldName("工作时长")
    @ApiModelProperty("工作时长（分钟），各上班时段合计－不计入工作时长的休息")
    @TableField(exist = false)
    private Integer workMinutes;

    @FieldName("时间段摘要")
    @ApiModelProperty("时间段摘要，格式如 09:00-18:00，由保存/修改时组装，列表直接读取")
    @TableField(exist = false)
    private String timeSummary;

    @FieldName("启用严重迟到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("启用严重迟到：0否 1是")
    @TableField(exist = false)
    private Integer severeLateFlag;

    @FieldName("严重迟到阈值")
    @ApiModelProperty("严重迟到阈值（分钟），1~240")
    @TableField(exist = false)
    private Integer severeLateMinutes;

    @FieldName("启用旷工迟到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("启用旷工迟到：0否 1是")
    @TableField(exist = false)
    private Integer absentLateFlag;

    @FieldName("旷工迟到阈值")
    @ApiModelProperty("旷工迟到阈值（分钟），1~360")
    @TableField(exist = false)
    private Integer absentLateMinutes;

    @FieldName("弹性上班最多可晚到")
    @ApiModelProperty("弹性：上班最多可晚到（分钟），0~480，弹性班次专用")
    @TableField(exist = false)
    private Integer flexLateMinutes;

    @FieldName("弹性下班最多可早走")
    @ApiModelProperty("弹性：下班最多可早走（分钟），0~480，弹性班次专用")
    @TableField(exist = false)
    private Integer flexEarlyMinutes;

    // ---------- 版本与系统字段（不参与 diff） ----------

    @ApiModelProperty("版本号，并发 CAS 防覆盖凭据（前端回传、保存时递增校验，非业务版本语义）")
    private Integer versionNo;

    @ApiModelProperty("是否系统初始化默认班次：0否 1是")
    private Integer defaultFlag;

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
    /**
     * 本次装载的不可变班次版本ID，运行与子表装配使用，不写入主档。
     */
    @TableField(exist = false)
    @ApiModelProperty(hidden = true)
    private Long shiftVersionId;

    /**
     * 班次级逻辑删除，历史版本与历史子表仍保留。
     */
    @TableLogic(value = "0", delval = "1")
    @ApiModelProperty("删除标志：0未删除 1已删除")
    private Integer deleteFlag;
}
