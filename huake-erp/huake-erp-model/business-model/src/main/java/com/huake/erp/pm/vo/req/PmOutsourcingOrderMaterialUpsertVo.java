package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmOutsourcingOrderMaterial;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外订单-物料信息
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
public class PmOutsourcingOrderMaterialUpsertVo extends PmOutsourcingOrderMaterial implements Serializable {

    /**
     * 获取skuBomKey
     *
     * @return skuBomKey
     */
    public String getSkuBomKey() {
        return this.getSkuPdId() + ":" + this.getBomId();
    }

}
