package com.huake.erp.print.api.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * ql-print 后台导出完成或失败的通知
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class QpJobDoneReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("任务 ID")
    private String jobId;

    @ApiModelProperty("done 完成 / failed 失败")
    private String status;

    @ApiModelProperty("单据编码")
    private String docCode;

    @ApiModelProperty("单据张数")
    private Integer count;

    @ApiModelProperty("pdf / xlsx")
    private String format;

    @ApiModelProperty("失败原因")
    private String error;
}
