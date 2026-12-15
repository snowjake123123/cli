package com.huake.erp.fms.customsgoods.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 货物报关单导入记录删除结果响应（删除联动，R-07/R-34）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo", description = "货物报关单导入记录删除结果响应")
public class FmsTaxRefundCustomsGoodsImportBatchDeleteRespVo {

    @ApiModelProperty("删除数据条数（批量/单一批次=删除的报关单票数，原件批次=清空的原件份数）")
    private Integer deletedCount;

    @ApiModelProperty("成功删除（批次标记为已删除）的批次数")
    private Integer deletedBatchCount;

    @ApiModelProperty("跳过条数（仅统计已被其他批次覆盖导入、本次未删除的数据）")
    private Integer skippedCount;

    @ApiModelProperty("被阻断的批次编号集合（批次内报关单已在退税备案库手动上传资料，不可删除，记录保留）")
    private List<String> blockedBatches;

    @ApiModelProperty("已被删除的批次编号列表（并发删除时后提交方收到已删除提示，AC-23）")
    private List<String> alreadyDeletedBatches;
}
