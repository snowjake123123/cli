package com.huake.erp.fms.customs.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 电子报关单导入结果明细分页参数。
 */
@Getter
@Setter
public class CustomsImportDetailPageReqVo extends PageVO {
    @ApiModelProperty("导入任务 ID")
    @NotNull(message = "{NotNull.CustomsImportDetailPageReqVo.taskId}")
    private Long taskId;

    @ApiModelProperty("处理结果状态：成功、跳过、失败或匹配异常")
    private Integer resultStatus;
}
