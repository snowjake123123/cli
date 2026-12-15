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
 * 自定义表单分类分页查询返回结果对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormCatalogPageRespVo", description = "表单分类分页返回")
public class SysCustomFormCatalogPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类id")
    private Long id;

    @ApiModelProperty("分类名称")
    private String catalogName;

    @ApiModelProperty("分类英文名称")
    private String catalogNameEn;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("分类类型 (1:系统内置 0:用户创建)")
    private Integer isSys;
}
