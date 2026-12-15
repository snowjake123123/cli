package com.huake.erp.file.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 文件管理漏斗具体内容
 *
 * @author zhangfan
 * @since 2024-05-22
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FileFunnelVo", description = "文件管理漏斗具体内容")
public class FileFunnelVo implements Serializable {

    /**
     * 漏斗值
     */
    @ApiModelProperty("漏斗值")
    private Long value;

    /**
     * 漏斗名称
     */
    @ApiModelProperty("漏斗名称")
    private String label;

}
