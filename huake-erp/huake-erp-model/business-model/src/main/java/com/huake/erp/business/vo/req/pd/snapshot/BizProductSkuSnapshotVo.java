package com.huake.erp.business.vo.req.pd.snapshot;

import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 产品SKU快照字段 VO
 *
 * @author xiaokang
 * @since 2025-04-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "BizProductSkuSnapshotVo 对象", description = "产品SKU快照字段 VO")
public class BizProductSkuSnapshotVo extends BizProductSkuSnapshot {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;


}
