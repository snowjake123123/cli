package com.huake.erp.fms.customsgoods.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货物报关单单证导入确认响应（R-03b/R-08）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportConfirmRespVo", description = "货物报关单单证导入确认响应")
public class FmsTaxRefundCustomsGoodsImportConfirmRespVo {

    @ApiModelProperty("异步导入任务 ID，大数据量转异步时返回，同步导入为 null")
    private String taskId;

    @ApiModelProperty("导入成功数量（报关单数）")
    private Integer successCount;

    @ApiModelProperty("导入失败数量（报关单数）")
    private Integer failCount;

    @ApiModelProperty("重复数据处理方式：COVER-覆盖导入（默认），SKIP-跳过导入")
    private String duplicateStrategy;

    @ApiModelProperty("重复数据条数")
    private Integer duplicateCount;

    @ApiModelProperty("原件导入成功份数，整体导入时返回")
    private Integer originalSuccessCount;

    @ApiModelProperty("原件导入失败份数，整体导入时返回")
    private Integer originalFailCount;

    @ApiModelProperty("未匹配报关单号的原件文件名清单，不挂票不阻断，可修正后重导")
    private List<String> unmatchedOriginals;

    @ApiModelProperty("本次导入批次编号")
    private String batchNo;
}
