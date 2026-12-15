package com.huake.erp.business.vo.req.pd.snapshot;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成订单SPU+SKU产品快照入参vo
 *
 * @author xiaokang
 * @since 2025-04-22
 */

@Getter
@Setter
@ToString
@ApiModel("生成订单SPU产品快照入参-产品信息")
public class GenerateSkuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 830298338247346972L;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品SKU参数")
    private List<GenerateSnapshotSpuParam.GenerateSnapshotSpuPdVo> skuPdParams;


    @Getter
    @Setter
    @ToString
    @ApiModel("生成订单SPU产品快照-产品SKU入参vo")
    public static class GenerateSnapshotSkuPdVo {

        @ApiModelProperty("产品skuId")
        private Long skuPdId;

        @ApiModelProperty("产品快照ID")
        private Long snapshotId;

        public GenerateSnapshotSkuPdVo(Long pdId, Long snapshotId) {
            this.skuPdId = pdId;
            this.snapshotId = snapshotId;
        }
    }
}
