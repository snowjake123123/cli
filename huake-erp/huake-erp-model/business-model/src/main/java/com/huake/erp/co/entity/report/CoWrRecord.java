package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 工作报告中心-报告主表（工作报告/季度复盘/年度述职统一）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_record")
@ApiModel(value = "CoWrRecord对象", description = "工作报告中心-报告主表")
@Setter
@Getter
public class CoWrRecord extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 报告ID
     */
    @TableId(value = "record_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("报告ID")
    private Long recordId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 业务大类：1工作报告 2季度复盘 3年度述职
     */
    @ApiModelProperty("业务大类 1工作报告 2季度复盘 3年度述职")
    private Integer recordType;

    /**
     * 子类型：1日报 2周报 3月报 4季度复盘 5年度述职
     */
    @ApiModelProperty("子类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    /**
     * 报告编号（BG/FP/SZ-YYMMDD-NNN，首次提交生成）
     */
    @ApiModelProperty("报告编号")
    private String code;

    /**
     * 报告名称（≤100）
     */
    @ApiModelProperty("报告名称")
    private String title;

    /**
     * 汇报人ID
     */
    @ApiModelProperty("汇报人ID")
    private Long reporterId;

    /**
     * 汇报人姓名
     */
    @ApiModelProperty("汇报人姓名")
    private String reporterName;

    /**
     * 汇报部门ID
     */
    @ApiModelProperty("汇报部门ID")
    private Long deptId;

    /**
     * 汇报部门名称
     */
    @ApiModelProperty("汇报部门名称")
    private String deptName;

    /**
     * 周期开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("周期开始时间")
    private Date periodStart;

    /**
     * 周期结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("周期结束时间")
    private Date periodEnd;

    /**
     * 规范化周期标识
     */
    @ApiModelProperty("规范化周期标识")
    private String periodKey;

    /**
     * 提交方式：1在线填写 2文件上传
     */
    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    /**
     * 命中规则ID（提交时快照）
     */
    @ApiModelProperty("命中规则ID")
    private Long ruleId;

    /**
     * 命中规则版本（提交时快照）
     */
    @ApiModelProperty("命中规则版本")
    private Integer ruleVersion;

    /**
     * 报告模板ID
     */
    @ApiModelProperty("报告模板ID")
    private Long templateId;

    /**
     * 报告模板版本
     */
    @ApiModelProperty("报告模板版本")
    private Integer templateVersion;

    /**
     * 提交截止时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交截止时间")
    private Date deadline;

    /**
     * 状态：1草稿 2已提交 3已审阅 4退回修改 5已归档
     */
    @ApiModelProperty("状态 1草稿 2已提交 3已审阅 4退回修改 5已归档")
    private Integer status;

    /**
     * 当前版本号（草稿为 0）
     */
    @ApiModelProperty("当前版本号")
    private Integer currentVersion;

    /**
     * 首次提交时间（逾期事实固化）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("首次提交时间")
    private Date firstSubmitTime;

    /**
     * 是否准时：0否 1是（首次提交判定并固化）
     */
    @TableField("is_on_time")
    @ApiModelProperty("是否准时 0否 1是")
    private Boolean isOnTime;

    /**
     * 是否逾期：0否 1是（首次提交判定并固化）
     */
    @TableField("late_flag")
    @ApiModelProperty("是否逾期 0否 1是")
    private Boolean lateFlag;

    /**
     * 归档前状态：1草稿 3已审阅（解除归档回退依据）
     */
    @ApiModelProperty("归档前状态")
    private Integer archivedFromStatus;

    /**
     * 归档人
     */
    @ApiModelProperty("归档人")
    private Long archiveBy;

    /**
     * 归档人姓名
     */
    @ApiModelProperty("归档人姓名")
    private String archiveName;

    /**
     * 归档时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("归档时间")
    private Date archiveTime;

    /**
     * 解除归档人
     */
    @ApiModelProperty("解除归档人")
    private Long unarchiveBy;

    /**
     * 解除归档人姓名
     */
    @ApiModelProperty("解除归档人姓名")
    private String unarchiveName;

    /**
     * 解除归档时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("解除归档时间")
    private Date unarchiveTime;

    /**
     * 解除归档原因
     */
    @ApiModelProperty("解除归档原因")
    private String unarchiveReason;

    /**
     * 修订次数（撤回 +1）
     */
    @ApiModelProperty("修订次数")
    private Integer revisionCount;

    /**
     * 主文件ID（文件方式）
     */
    @ApiModelProperty("主文件ID")
    private Long primaryFileId;

    /**
     * 附加附件ID（逗号分隔）
     */
    @ApiModelProperty("附加附件ID（逗号分隔）")
    private String attachFileIds;

    /**
     * 追加抄送人ID（逗号分隔，提交时并入抄送收件人）
     */
    @ApiModelProperty("追加抄送人ID（逗号分隔）")
    private String addCcUserIds;

    /**
     * 乐观锁版本
     */
    @Version
    @ApiModelProperty("乐观锁版本")
    private Integer version;
}
