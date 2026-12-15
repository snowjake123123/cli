package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "EnableOrDisableReqVo", description = "启用停用公用VO对象")
public class FileTokenVo {

    @ApiModelProperty("accessKeySecret")
    private String accessKeySecret;

    @ApiModelProperty("accessKeyId")
    private String accessKeyId;

    @ApiModelProperty("从STS服务获取的安全令牌")
    private String stsToken;

    @ApiModelProperty("所在区域")
    private String region;

    @ApiModelProperty("桶名称")
    private String bucket;

    @ApiModelProperty("文件上传目录")
    private String uploadDirectory;
}
