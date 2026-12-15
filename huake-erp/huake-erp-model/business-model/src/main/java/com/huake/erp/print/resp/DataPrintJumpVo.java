package com.huake.erp.print.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 打印模板返回数据
 *
 * @author heyangyang
 * @since 2024-03-13
 */
@Getter
@Setter
@ToString
public class DataPrintJumpVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("模板类型 0-设计器设计的模板信息 1-word模板")
    private Integer templateType;

    @ApiModelProperty("下载模板跳转地址")
    private String jumpUrl;

    @ApiModelProperty("下载名称")
    private String fileName;

}
