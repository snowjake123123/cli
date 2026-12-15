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
@ApiModel(value = "sysFieldPrintVo", description = "打印模板-字段")
public class SysFieldPrintVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8975525053846177418L;

    @ApiModelProperty("字段ID")
    private Long fieldId;

    @ApiModelProperty(value = "字段代码")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;
}
