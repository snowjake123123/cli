package com.huake.erp.print.api.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 带票据的 ql-print 地址
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class PrintUrlRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("浏览器打开的地址（一次性票据，5 分钟内有效）")
    private String url;
}
