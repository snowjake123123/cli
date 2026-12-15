package com.huake.erp.fms.customs.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 电子报关单 XML 导入参数。
 */
@Getter
@Setter
public class CustomsDeclarationImportReqVo {
    @ApiModelProperty("预上传 XML 文件 ID，文件内容从文件服务读取")
    @NotNull(message = "{NotNull.CustomsDeclarationImportReqVo.fileId}")
    private Long fileId;

}
