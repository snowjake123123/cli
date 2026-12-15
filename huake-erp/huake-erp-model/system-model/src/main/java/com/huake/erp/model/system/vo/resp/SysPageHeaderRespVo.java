package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 页眉数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-18
 */
@Getter
@Setter
@ToString
@ApiModel("页眉数据响应实体类")
public class SysPageHeaderRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8553604818220451054L;

    @ApiModelProperty("公司logo")
    private String logoPath;

    @ApiModelProperty("系统标题")
    private String systemTitle;

    @ApiModelProperty("页眉logo")
    private String headerLogoPath;

    @ApiModelProperty("文件上传配置")
    private String fileUploadType;
}
