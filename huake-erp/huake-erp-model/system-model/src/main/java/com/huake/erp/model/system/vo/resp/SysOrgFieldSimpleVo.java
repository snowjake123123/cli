package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 字段
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Data
@ApiModel(value = "sysOrgFieldSimpleVo", description = "字段")
public class SysOrgFieldSimpleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6285232348997837499L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("字段ID")
    private Long fieldId;

    @ApiModelProperty(value = "字段代码")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    @ApiModelProperty(value = "字段类型 1-系统字段 2-自定义字段")
    private Integer fieldType;

    @ApiModelProperty(value = "是否显示 true-是 false-否")
    private Boolean isShow;

    private Boolean isHidden;
    private Integer sort;
}
