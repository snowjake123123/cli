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
 * 更新订单SPU产品快照入参vo
 *
 * @author xiaokang
 * @since 2025-04-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "UpdateSnapshotSpuParam 对象", description = "更新订单SPU产品快照入参vo")
public class UpdateSnapshotSpuParam extends GenerateSnapshotSpuParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "删除产品ID集合")
    private List<Long> delPdIds;

    public UpdateSnapshotSpuParam(Long orderId, Integer orderType, List<GenerateSnapshotSpuPdVo> pdIds, List<Long> delPdIds) {
        super(orderId, orderType, pdIds);
        this.delPdIds = delPdIds;
    }
}
