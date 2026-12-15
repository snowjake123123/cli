package com.huake.erp.wms.vo.req;

import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 出运计划单-产品关联
 *
 * @author wangkai
 * @since 2023-04-27
 */
@Accessors(chain = true)
@Builder
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceProductVo", description = "出运计划单产品信息保存入参 VO")
public class WmsInvoiceProductVo extends BizCommonSpuSnapshotVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    /**
     * 订单数量
     */
    private BigDecimal orderNum;
    /**
     * 单价
     */
    private BigDecimal price;

    /**
     * 产品SKU列表
     */
    private List<WmsInvoiceProductSku> skuList;
}
