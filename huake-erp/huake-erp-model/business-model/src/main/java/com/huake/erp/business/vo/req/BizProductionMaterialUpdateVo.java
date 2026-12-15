package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizProductionMaterial;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 产品物料信息
 *
 * @author heyangyang
 * @since 2025-07-15
 */

@Getter
@Setter
public class BizProductionMaterialUpdateVo extends BizProductionMaterial implements Serializable {

    /**
     * 获取skuBomKey
     *
     * @return skuBomKey
     */
    public String getSkuBomKey() {
        return this.getSkuPdId() + ":" + this.getBomId();
    }

}
