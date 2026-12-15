package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-报告分页返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordPageRespVo", description = "工作报告中心-报告分页返回数据")
public class CoWrRecordPageRespVo implements Serializable {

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

    @ApiModelProperty("命中规则ID（用于截止时间兜底展示）")
    private Long ruleId;

    @ApiModelProperty("是否逾期")
    private Boolean lateFlag;

    @ApiModelProperty("状态 1草稿 2已提交 3已审阅 4退回修改 5已归档")
    private Integer status;

    @ApiModelProperty("状态名称")
    private String statusName;

    @ApiModelProperty("当前版本号")
    private Integer currentVersion;

    @ApiModelProperty("应审阅人数")
    private Integer reviewTotal;

    @ApiModelProperty("已审阅人数")
    private Integer reviewDone;

    @ApiModelProperty("审阅进度展示文案")
    private String reviewProgressShow;

    @ApiModelProperty("审阅人姓名（多个逗号分隔）")
    private String reviewerNames;

    @ApiModelProperty("审阅人ID:姓名（多个逗号分隔）")
    private String reviewerPairs;

    @ApiModelProperty("抄送人姓名（多个逗号分隔）")
    private String ccNames;

    @ApiModelProperty("抄送人ID:姓名（多个逗号分隔）")
    private String ccPairs;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
