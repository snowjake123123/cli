package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 拣配包装手工分配保存请求。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配保存请求")
public class WmsPackingAllocationSaveReqVo extends WmsPackingAllocationDetailReqVo {

    /**
     * 全部 SKU 的保存行集合，整产品行一次保存，是完整目标集合而非增量。
     */
    @Valid
    @NotEmpty
    @ApiModelProperty("全部 SKU 的保存行集合，整产品行一次保存")
    private List<WmsPackingAllocationSaveItemReqVo> allocationItems;
    /**
     * 过期库存选择原因，确认后必填，最大 500 字符。
     */
    @Size(max = 500)
    @ApiModelProperty("过期库存选择原因，确认后必填")
    private String expiredSelectionReason;
}
