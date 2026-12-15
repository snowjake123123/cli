package com.huake.erp.flashnote.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 云记导入参数：文件已由浏览器分片直传到 OSS（先调 /flash-note/import/token 拿只能写这一个对象的临时凭证）。
 *
 * @author kian
 * @since 2026-11-19
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("AI 云记导入参数")
public class FlashNoteImportReq extends FlashNoteUploadReq {

    @ApiModelProperty("OSS 对象 key（取临时凭证时返回）")
    private String objectKey;

    @ApiModelProperty("原文件名")
    private String fileName;
}
