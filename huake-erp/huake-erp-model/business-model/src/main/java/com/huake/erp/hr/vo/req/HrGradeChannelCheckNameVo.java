package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 职级通道校验名称 VO
 *
 * @author lwk
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeChannelCheckNameVo", description = "职级通道校验名称参数")
public class HrGradeChannelCheckNameVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID（编辑时传入）")
    private Long id;

    @NotBlank(message = "{NotBlank.HrGradeChannelSaveVo.channelName}")
    @Size(max = 20, message = "{Size.HrGradeChannelSaveVo.channelName}")
    @ApiModelProperty("通道名称")
    private String channelName;
}
