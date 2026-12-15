package com.huake.erp.business.vo.resp.supply;

import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 供货计划单产品sku信息
 *
 * @author heyangyang
 * @since 2026-04-22
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizSupplyPlanProductSkuHistoryVo extends BizCommonSkuSnapshotVo {

    @ApiModelProperty("产品spuid")
    private Long productId;

}
