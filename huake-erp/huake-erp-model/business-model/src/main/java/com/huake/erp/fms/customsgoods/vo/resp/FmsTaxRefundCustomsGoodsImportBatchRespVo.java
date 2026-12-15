package com.huake.erp.fms.customsgoods.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 货物报关单导入记录响应（复用 biz_import_batch，R-07）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FmsTaxRefundCustomsGoodsImportBatchRespVo", description = "货物报关单导入记录响应")
public class FmsTaxRefundCustomsGoodsImportBatchRespVo {

    @ApiModelProperty("导入批次 ID")
    private Long batchId;

    @ApiModelProperty("导入批次编号")
    private String batchNo;

    @ApiModelProperty("业务类型：货物报关单批量导入/货物报关单单一导入/货物报关单单证导入（原件）")
    private String billType;

    @ApiModelProperty("导入数据量=实际导入成功的数据量：批量导入=成功导入的行数，单一导入=成功导入的excel数量，原件导入=成功导入的原件数")
    private Integer importCount;

    @ApiModelProperty("是否删除：true-批次数据已删除（记录保留）")
    private Boolean deleted;

    @ApiModelProperty("导入人姓名，数据权限锚定依据")
    private String createByName;

    @ApiModelProperty("导入日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
