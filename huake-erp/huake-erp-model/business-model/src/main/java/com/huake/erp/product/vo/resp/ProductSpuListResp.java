package com.huake.erp.product.vo.resp;


import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售选产品列表-Spu
 *
 * @author kimi
 * @since 2023-04-06
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductSpuListResp", description = "销售选产品列表-Spu")
public class ProductSpuListResp extends BizCommonSpuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 648668394635820090L;

    @ApiModelProperty("产品分类")
    private String categoryCnName;

    @ApiModelProperty("产品状态")
    private Integer pdType;
}
