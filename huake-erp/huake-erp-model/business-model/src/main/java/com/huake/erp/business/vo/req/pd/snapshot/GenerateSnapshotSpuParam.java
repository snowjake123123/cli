package com.huake.erp.business.vo.req.pd.snapshot;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成订单SPU产品快照入参vo
 *
 * @author xiaokang
 * @since 2025-04-21
 */
@Getter
@Setter
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "GenerateSnapshotSpuParam 对象", description = "生成订单SPU产品快照入参vo")
public class GenerateSnapshotSpuParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单类型")
    private Integer orderType;

    @ApiModelProperty(value = "产品ID")
    private List<GenerateSnapshotSpuPdVo> pdParams;


    @Getter
    @Setter
    @ToString
    @ApiModel("生成订单SPU产品快照-产品入参vo")
    public static class GenerateSnapshotSpuPdVo {

        @ApiModelProperty("产品id")
        private Long pdId;

        @ApiModelProperty("产品快照ID")
        private Long snapshotId;

        @ApiModelProperty("源产品快照ID 仅限复制单据时使用")
        private Long sourceSnapshotId;

        public GenerateSnapshotSpuPdVo(Long pdId, Long snapshotId) {
            this.pdId = pdId;
            this.snapshotId = snapshotId;
        }

        public GenerateSnapshotSpuPdVo(Long pdId, Long snapshotId, Long sourceSnapshotId) {
            this.pdId = pdId;
            this.snapshotId = snapshotId;
            this.sourceSnapshotId = sourceSnapshotId;
        }
    }

}
