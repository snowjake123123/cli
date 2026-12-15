package com.huake.erp.flashnote.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 云记导入的上传凭证：只能写 objectKey 这一个对象（分片上传、断点续传）。
 *
 * @author kian
 * @since 2026-11-19
 */
@Data
@ApiModel("AI 云记导入上传凭证")
public class FlashNoteImportTokenResp implements Serializable {

    @ApiModelProperty("临时 AccessKeyId")
    private String accessKeyId;

    @ApiModelProperty("临时 AccessKeySecret")
    private String accessKeySecret;

    @ApiModelProperty("安全令牌")
    private String stsToken;

    @ApiModelProperty("桶")
    private String bucket;

    @ApiModelProperty("地域，如 cn-hangzhou")
    private String region;

    @ApiModelProperty("要上传到的对象 key")
    private String objectKey;

    @ApiModelProperty("是否视频（视频导入后会先抽音轨）")
    private Boolean video;
}
