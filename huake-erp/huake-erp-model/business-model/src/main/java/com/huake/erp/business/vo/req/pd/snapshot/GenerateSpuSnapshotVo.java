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
 * 生成订单SKU产品快照入参
 *
 * @author xiaokang
 * @since 2025-04-22
 */

@Getter
@Setter
@ToString
@ApiModel("生成订单SKU产品快照入参-产品信息")
public class GenerateSpuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 830298338247346972L;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品ID")
    private List<GenerateSnapshotSpuParam.GenerateSnapshotSpuPdVo> skuPdIdVos;


    @Getter
    @Setter
    @ToString
    @ApiModel("生成订单SPU产品快照-产品入参vo")
    public static class GenerateSnapshotPdVo {

        @ApiModelProperty("产品id")
        private Long pdId;

        @ApiModelProperty("产品快照ID")
        private Long snapshotId;

        public GenerateSnapshotPdVo(Long pdId, Long snapshotId) {
            this.pdId = pdId;
            this.snapshotId = snapshotId;
        }
    }
}
