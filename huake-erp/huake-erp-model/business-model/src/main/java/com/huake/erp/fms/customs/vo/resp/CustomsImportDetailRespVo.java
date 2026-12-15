package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 电子报关单导入结果明细响应。
 */
@Getter
@Setter
public class CustomsImportDetailRespVo {
    @ApiModelProperty("导入结果明细 ID")
    private Long id;

    @ApiModelProperty("导入任务 ID")
    private Long importTaskId;

    @ApiModelProperty("来源文件 ID")
    private Long sourceFileId;

    @ApiModelProperty("来源文件名称")
    private String sourceFileName;

    @ApiModelProperty("来源文件哈希值")
    private String sourceFileHash;

    @ApiModelProperty("报关单在来源文件中的序号")
    private Integer sourceIndex;

    @ApiModelProperty("解析出的报关单号")
    private String customsNo;

    @ApiModelProperty("处理结果状态")
    private Integer resultStatus;

    @ApiModelProperty("处理结果机器码")
    private String resultCode;

    @ApiModelProperty("处理结果参数或说明")
    private String resultMessage;

    @ApiModelProperty("处理完成时间")
    private Date processedTime;
}
