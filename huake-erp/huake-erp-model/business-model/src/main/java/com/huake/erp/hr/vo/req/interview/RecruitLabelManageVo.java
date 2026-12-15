package com.huake.erp.hr.vo.req.interview;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 人力资源标签信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-05
 */
@Getter
@Setter
@ToString
@ApiModel("人力资源标签信息")
public class RecruitLabelManageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8957757349629318924L;

    @ApiModelProperty("标签类型；1-面试管理标签；2-人才档案标签")
    @NotNull(message = "{NotNull.RecruitLabelManageVo.type}")
    private Integer type;

    @NotBlank(message = "{NotBlank.RecruitLabelManageVo.colour}")
    @ApiModelProperty("标签颜色")
    private String colour;

    @NotBlank(message = "{NotBlank.RecruitLabelManageVo.description}")
    @ApiModelProperty("信息值")
    private String description;

}
