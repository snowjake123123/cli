package com.huake.erp.business.vo.req.pd.snapshot;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成订单SKU产品快照入参vo
 *
 * @author xiaokang
 * @since 2025-04-21
 */
@Getter
@Setter
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "GenerateSnapshotSkuParam 对象", description = "生成订单SKU产品快照入参vo")
public class GenerateSnapshotSkuParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单类型")
    private Integer orderType;

    @ApiModelProperty(value = "产品参数")
    private List<GenerateSkuSnapshotVo> pdParams;

}
