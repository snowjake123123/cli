package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-报告保存参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordSaveReqVo", description = "工作报告中心-报告保存参数")
public class CoWrRecordSaveReqVo implements Serializable {

    @ApiModelProperty("报告ID（编辑时必填）")
    private Long recordId;

    @ApiModelProperty("汇报人ID（不传默认当前登录人）")
    private Long reporterId;

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("报告名称（≤100）")
    private String title;

    @ApiModelProperty("汇报部门ID")
    private Long deptId;

    @ApiModelProperty("汇报部门名称")
    private String deptName;

    @ApiModelProperty("提交方式 1在线填写 2文件上传")
    private Integer submitMode;

    @ApiModelProperty("报告模板ID")
    private Long templateId;

    @ApiModelProperty("追加抄送人ID集合")
    private List<Long> addCcUserIds;

    @ApiModelProperty("周期参数（日报 yyyy-MM-dd；周报 yyyy-MM-dd；月报 yyyy-MM；季度 yyyy-Qn；年度 yyyy）")
    private String periodParam;

    @ApiModelProperty("模板字段值JSON")
    private String contentJson;

    @ApiModelProperty("主文件ID（文件方式）")
    private Long primaryFileId;

    @ApiModelProperty("附加附件ID集合")
    private List<Long> attachFileIds;
}
