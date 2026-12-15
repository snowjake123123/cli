package com.huake.erp.print.api.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * ql-print 设计器搜索真实单据
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class QpRecordsReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("单据编码")
    private String docCode;

    @ApiModelProperty("关键字")
    private String keyword;

    @ApiModelProperty("页码")
    private Integer page;

    @ApiModelProperty("每页条数")
    private Integer size;
}
