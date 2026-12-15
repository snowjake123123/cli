package com.huake.erp.business.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公告发布范围项（指定部门/指定人员）
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@ToString
@ApiModel("公告发布范围项")
public class BizOaAnnouncementScopeDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "{NotNull.BizOaAnnouncementScopeDto.scopeType}")
    @ApiModelProperty(value = "范围类型:2指定部门 3指定人员 4指定角色", required = true)
    private Integer scopeType;

    @NotNull(message = "{NotNull.BizOaAnnouncementScopeDto.targetId}")
    @ApiModelProperty(value = "目标ID(部门ID或人员ID)", required = true)
    private Long targetId;

    @ApiModelProperty(value = "目标名称(部门/人员名)")
    private String targetName;
}
