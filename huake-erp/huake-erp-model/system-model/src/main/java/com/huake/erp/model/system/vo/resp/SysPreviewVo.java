package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 预览返回 VO
 *
 * @author alan
 * @since 2023-11-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "previewVO", description = "预览返回VO")
public class SysPreviewVo {
    @Serial
    private static final long serialVersionUID = -88550322821661524L;

    @ApiModelProperty("文件预览地址")
    private String filePreview;

    @ApiModelProperty("限时访问地址")
    private String signatureUrl;

}
