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

/**
 * 自定义表单组装与设计详情展示视图对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormDetailRespVo", description = "表单详情返回")
public class SysCustomFormDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单ID")
    private Long id;

    @ApiModelProperty("分类ID")
    private Long catalogId;

    @ApiModelProperty("表单名称")
    private String formName;

    @ApiModelProperty("表单描述")
    private String description;

    @ApiModelProperty("表单状态")
    private Integer formStatus;

    @ApiModelProperty("表单来源")
    private Integer formSource;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("基础设置")
    private BasicSetting basicSetting;

    @ApiModelProperty("表单设计")
    private DesignSetting designSetting;

    @ApiModelProperty("审批设置")
    private ApprovalSetting approvalSetting;
}
