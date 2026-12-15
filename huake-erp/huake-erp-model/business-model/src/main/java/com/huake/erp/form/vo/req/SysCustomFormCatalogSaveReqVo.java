package com.huake.erp.form.vo.req;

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
 * 表单分类保存入参
 *
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormCatalogSaveReqVo", description = "表单分类保存入参")
public class SysCustomFormCatalogSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类ID，编辑时必填，新增时为空")
    private Long id;

    @NotBlank(message = "{NotBlank.SysCustomFormCatalogSaveReqVo.catalogName}")
    @Size(max = 128, message = "{Size.SysCustomFormCatalogSaveReqVo.catalogName}")
    @ApiModelProperty("分类名称")
    private String catalogName;

    @ApiModelProperty("分类英文名称")
    private String catalogNameEn;

    @ApiModelProperty("分类类型 (1:系统内置 0:用户创建)，不传默认为用户创建")
    private Integer isSys;
}
