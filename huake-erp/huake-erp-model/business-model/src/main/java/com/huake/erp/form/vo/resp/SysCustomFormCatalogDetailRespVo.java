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
 * 表单分类详情返回
 *
 * @since 2026-03-14
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormCatalogDetailRespVo", description = "表单分类详情返回")
public class SysCustomFormCatalogDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类名称")
    private String catalogName;

    @ApiModelProperty("分类英文名称")
    private String catalogNameEn;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
