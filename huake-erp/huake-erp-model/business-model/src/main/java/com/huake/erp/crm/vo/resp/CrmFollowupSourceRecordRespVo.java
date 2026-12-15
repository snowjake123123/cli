package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.i18n.I18nParam;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户商机待跟进原因来源记录。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowupSourceRecordRespVo", description = "客户待跟进原因来源记录")
public class CrmFollowupSourceRecordRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 待跟进事项 ID；团队日程直接读取来源时为空，通过来源日程、执行实例和人员定位。
     */
    @ApiModelProperty("待跟进事项 ID")
    private Long itemId;

    /**
     * 五类原因编码。
     */
    @ApiModelProperty("原因类别编码")
    private Integer reasonType;

    /**
     * 来源类型：2邮件、3指导建议、4日程。
     */
    @ApiModelProperty("来源类型")
    private Integer sourceType;

    /**
     * 来源主键。
     */
    @ApiModelProperty("来源主键")
    private Long sourceId;

    /**
     * 来源子键，例如日程执行 ID。
     */
    @ApiModelProperty("来源子键")
    private Long sourceSubId;

    /**
     * 来源所属人员 ID；团队日程为实际日程人员，其他原因沿用分管人员。
     */
    @ApiModelProperty("来源所属人员 ID")
    private Long ownerUserId;

    /**
     * 来源所属人员姓名；团队日程保留实际日程人员姓名。
     */
    @ApiModelProperty("来源所属人员姓名")
    private String ownerName;

    /**
     * 原指导建议保存的指导人姓名；非指导建议或原建议缺失时为空。
     */
    @ApiModelProperty("指导人姓名")
    private String mentor;

    /**
     * 原指导建议的指导时间，沿用详情的更新时间，缺失时使用创建时间。
     * 按北京时间 yyyy-MM-dd HH:mm 返回；非指导建议或原建议缺失时为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty(value = "指导时间，北京时间 yyyy-MM-dd HH:mm", example = "2026-10-20 11:00")
    private Date guidanceTime;

    /**
     * 本轮提醒首次触发时点。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("首次触发时间")
    private Date triggeredAt;

    /**
     * 来源模块允许列表展示的轻量摘要。
     */
    @ApiModelProperty("来源摘要")
    private String summary;

    /**
     * 原记录查看入口是否可用；邮件复用原模块，建议和日程按来源权限判断。
     */
    @ApiModelProperty("当前是否可查看原记录")
    private Boolean canView;

    /**
     * 邮件发件人员。
     */
    @ApiModelProperty("邮件发件人员摘要")
    private String mailFrom;

    /**
     * 邮件收件人员。
     */
    @ApiModelProperty("邮件收件人员摘要")
    private String mailTo;

    /**
     * 邮件发件人展示姓名；无法确认姓名时保留邮箱地址。
     */
    @ApiModelProperty("邮件发件人展示姓名")
    private String mailFromName;

    /**
     * 邮件收件人展示姓名，多个收件人使用顿号分隔；无法确认姓名时保留邮箱地址。
     */
    @ApiModelProperty("邮件收件人展示姓名")
    private String mailToName;

    /**
     * 原邮件发送时间，北京时间 yyyy-MM-dd HH:mm；非邮件或原信缺失时为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty(value = "邮件发送时间，yyyy-MM-dd HH:mm", example = "2024-09-13 10:22")
    private Date sendTime;

    /**
     * 日程被指派人 ID，对应原日程“指派给”的当前行执行人员；非日程为空。
     */
    @ApiModelProperty("日程被指派人 ID")
    private Long assigneeUserId;

    /**
     * 日程被指派人姓名，不使用日程创建人代替；非日程为空。
     */
    @ApiModelProperty("日程被指派人姓名")
    private String assigneeName;

    /**
     * 完整日程内容，按当前语言转换，供列表展开查看；非日程为空。
     */
    @ApiModelProperty("完整日程内容")
    private String scheduleContent;

    /**
     * 日程内容的国际化参数，仅供后端生成展示内容。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private I18nParam scheduleContentI18n;

    /**
     * 日程执行日期，来自该执行实例的 execute_time，按北京时间 yyyy-MM-dd 返回。
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "日程日期，yyyy-MM-dd", example = "2024-09-13")
    private Date scheduleTime;

    /**
     * 日程截止时间，与执行日期来自同一个 execute_time，按北京时间 yyyy-MM-dd HH:mm 返回。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty(value = "日程截止时间，yyyy-MM-dd HH:mm", example = "2024-09-13 10:22")
    private Date deadlineAt;

}
