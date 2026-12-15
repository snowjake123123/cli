package com.huake.erp.form.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单审批设置请求对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FormApprovalSettingReqVo", description = "审批设置")
public class ApprovalSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("流程模型ID")
    private Long id;

    @ApiModelProperty("流程名称")
    private String name;

    @ApiModelProperty(value = "流程描述")
    private String description;

    @ApiModelProperty("BPMN内容")
    private String bpmn;

    @ApiModelProperty("通过触发器")
    private String agreeTrigger;

    @ApiModelProperty("驳回触发器")
    private String rejectTrigger;

    @ApiModelProperty("拒绝触发器")
    private String returnTrigger;

    @ApiModelProperty("取消触发器")
    private String cancelTrigger;
}
