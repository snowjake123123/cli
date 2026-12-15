package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-报告详情返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordDetailRespVo", description = "工作报告中心-报告详情返回数据")
public class CoWrRecordDetailRespVo implements Serializable {

    @ApiModelProperty("报告ID")
    private Long recordId;

    @ApiModelProperty("报告编号")
    private String code;

    @ApiModelProperty("报告名称")
    private String title;

    @ApiModelProperty("汇报人ID")
    private Long reporterId;

    @ApiModelProperty("汇报人姓名")
    private String reporterName;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("汇报部门ID")
    private Long deptId;

    @ApiModelProperty("汇报部门名称")
    private String deptName;

    @ApiModelProperty("业务大类 1工作报告 2季度复盘 3年度述职")
    private Integer recordType;

    @ApiModelProperty("报告类型")
    private Integer reportType;

    @ApiModelProperty("报告类型名称")
    private String reportTypeName;

    @ApiModelProperty("周期开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date periodStart;

    @ApiModelProperty("周期结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date periodEnd;

    @ApiModelProperty("规范化周期标识")
    private String periodKey;

    @ApiModelProperty("周期展示文案")
    private String periodShow;

    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    @ApiModelProperty("提交截止时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deadline;

    @ApiModelProperty("是否逾期")
    private Boolean lateFlag;

    @ApiModelProperty("首次提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date firstSubmitTime;

    @ApiModelProperty("状态 1草稿 2已提交 3已审阅 4退回修改 5已归档")
    private Integer status;

    @ApiModelProperty("状态名称")
    private String statusName;

    @ApiModelProperty("当前版本号")
    private Integer currentVersion;

    @ApiModelProperty("当前版本ID")
    private Long versionId;

    @ApiModelProperty("当前版本号（版本表）")
    private Integer versionNo;

    @ApiModelProperty("审阅进度展示（已审阅/应审阅，无需审阅时为空）")
    private String reviewProgressShow;

    @ApiModelProperty("模板字段值JSON")
    private String contentJson;

    @ApiModelProperty("命中规则ID")
    private Long ruleId;

    @ApiModelProperty("命中规则名称")
    private String ruleName;

    @ApiModelProperty("命中规则版本")
    private Integer ruleVersion;

    @ApiModelProperty("报告模板ID")
    private Long templateId;

    @ApiModelProperty("报告模板名称")
    private String templateName;

    @ApiModelProperty("报告模板版本")
    private Integer templateVersion;

    @ApiModelProperty("主文件ID")
    private Long primaryFileId;

    @ApiModelProperty("主文件列表")
    private List<SysFile> mainFiles;

    @ApiModelProperty("附加附件列表")
    private List<SysFile> attachFiles;

    @ApiModelProperty("归档前状态")
    private Integer archivedFromStatus;

    @ApiModelProperty("归档时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date archiveTime;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("审阅人姓名（多个逗号分隔）")
    private String reviewerNames;

    @ApiModelProperty("追加抄送人ID集合")
    private List<Long> addCcUserIds;

    @ApiModelProperty("抄送人姓名（多个逗号分隔）")
    private String ccNames;

    @ApiModelProperty("收件人列表")
    private List<CoWrRecipientRespVo> recipientList;

    @ApiModelProperty("是否可编辑")
    private Boolean canEdit;

    @ApiModelProperty("是否可提交")
    private Boolean canSubmit;

    @ApiModelProperty("是否可撤回")
    private Boolean canWithdraw;

    @ApiModelProperty("是否可审阅")
    private Boolean canReview;

    @ApiModelProperty("是否可退回")
    private Boolean canReturn;

    @ApiModelProperty("是否可归档")
    private Boolean canArchive;

    @ApiModelProperty("是否可解除归档")
    private Boolean canUnarchive;

    @ApiModelProperty("是否可删除")
    private Boolean canDelete;
}
