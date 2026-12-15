package com.huake.erp.form.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.Map;

/**
 * 自定义表单申请详情数据展示视图对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplyDetailRespVo", description = "我的申请详情返回")
public class SysCustomFormApplyDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请单ID")
    private Long id;

    @ApiModelProperty("单据编号")
    private String code;

    @ApiModelProperty("表单历史版本ID")
    private Long formId;

    @ApiModelProperty("表单名称")
    private String formName;

    @ApiModelProperty("申请绑定的历史版本ID")
    private Long historyId;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("单据状态 (1:未完成, 2:执行中, 3:已完成)")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("申请人ID")
    private Long preparedBy;

    @ApiModelProperty("申请人")
    private String preparedName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("表单数据")
    private Map<String, Object> formData;

    @ApiModelProperty("表单设计")
    private DesignSetting designSetting;

    @ApiModelProperty("审批设置")
    private ApprovalSetting approvalSetting;
}

