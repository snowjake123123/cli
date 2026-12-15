package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
@ApiModel(value = "sysFieldVo", description = "字段")
public class SysFieldVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8975525053846177418L;

    @ApiModelProperty("字段ID")
    private Long fieldId;

    @ApiModelProperty("单据ID")
    private Long billId;

    @ApiModelProperty(value = "字段代码")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    @ApiModelProperty(value = "字段类型 1-系统字段 2-自定义字段")
    private Integer fieldType;

    @ApiModelProperty(value = "是否启用 true-是 false-否")
    private Boolean isEnable;

    @ApiModelProperty(value = "是否必录 true-是 false-否")
    private Boolean isRequired;

    @ApiModelProperty(value = "是否存在 true-是 false-否")
    @JsonIgnore
    private Boolean isExists;
}
