package com.huake.erp.fms.customsgoods.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 货物报关单导入记录批量删除参数（删除联动，R-07）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FmsTaxRefundCustomsGoodsImportBatchDeleteReqVo {

    @ApiModelProperty("导入批次 ID 集合")
    @NotEmpty(message = "导入批次 ID 不能为空")
    private List<Long> batchIds;
}
