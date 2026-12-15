package com.huake.erp.file.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 文件管理漏斗内容返回数据
 *
 * @author zhangfan
 * @since 2024-05-22
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FileFunnelRespVo", description = "文件管理漏斗内容返回数据")
public class FileFunnelRespVo implements Serializable {

    /**
     * 类型
     */
    @ApiModelProperty("类型")
    private List<FileFunnelVo> typeFunnel;

}
