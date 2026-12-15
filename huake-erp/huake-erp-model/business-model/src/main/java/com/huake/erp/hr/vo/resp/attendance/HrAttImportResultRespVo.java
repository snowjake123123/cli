package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 第四步导入结果及历史批次详情，不包含人员映射或导入计划。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("考勤导入最终结果")
public class HrAttImportResultRespVo {
    /**
     * 批次状态、操作人、时间及最终行结果计数。
     */
    @ApiModelProperty("批次状态、操作人、时间及最终行结果计数")
    private HrAttImportBatchRespVo batch;

    /**
     * 按上传顺序返回的来源附件摘要。
     */
    @ApiModelProperty("按上传顺序返回的来源附件摘要")
    private List<HrAttImportFileRespVo> files;

    /**
     * 结束批次最多100条非成功来源行，包含文件名与Excel物理行号。
     */
    @ApiModelProperty("结束批次最多100条非成功来源行；完整数据通过问题报告下载")
    private List<HrAttImportRowRespVo> problemRows;

    /**
     * 问题报告文件关联ID，尚未生成时为空；下载接口按batchId调用。
     */
    @ApiModelProperty("问题报告文件关联ID，尚未生成时为空")
    private Long reportRelatedId;
}
