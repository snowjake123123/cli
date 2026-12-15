package com.huake.erp.file.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 获取OSS上传token参数
 *
 * @author lwk
 * @date 2025/09/24
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "OssTokenReqVo", description = "获取OSS上传token参数")
public class OssTokenReqVo implements Serializable {


    @Serial
    private static final long serialVersionUID = -8866442581308871752L;
    
    @ApiModelProperty("对象类型")
    private Integer objType;
    /**
     * durationSeconds为token有效时间，临时访问凭证的有效时间，单位为秒。最小值为900，最大值以当前角色设定的最大会话时间为准。
     * 当前角色最大会话时间取值范围为900秒~3600秒
     */
    @ApiModelProperty("token有效时间")
    private Long durationSeconds;

    /**
     * 是否强制刷新token
     */
    @ApiModelProperty("是否强制刷新token")
    private Boolean forceFresh;
}
