package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 职级校验名称 VO
 *
 * @author lwk
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeLevelCheckNameVo", description = "职级校验名称参数")
public class HrGradeLevelCheckNameVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID（编辑时传入）")
    private Long id;

    @NotBlank(message = "{NotBlank.HrGradeLevelSaveVo.levelName}")
    @Size(max = 20, message = "{Size.HrGradeLevelSaveVo.levelName}")
    @ApiModelProperty("职级名称")
    private String levelName;

    @NotNull(message = "{NotNull.HrGradeLevelSaveVo.channelId}")
    @ApiModelProperty("所属职级通道ID")
    private Long channelId;
}
