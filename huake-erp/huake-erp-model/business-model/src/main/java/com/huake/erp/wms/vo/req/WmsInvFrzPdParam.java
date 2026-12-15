package com.huake.erp.wms.vo.req;


import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 库存-冻结参数-产品仓库信息
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@ApiModel(value = "wmsInvFrzPdParam", description = "库存-冻结参数-产品仓库信息")
public class WmsInvFrzPdParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 3761015113906186780L;

    /**
     * 产品ID: 必传
     */
    private Long skuPdId;

    /**
     * 仓库ID: 必传
     */
    private Long warehouseId;

    /**
     * 仓位信息
     */
    private List<WmsInvPos> posCountList = new ArrayList<>();

    /**
     * 添加默认仓位数量
     *
     * @param count 数量
     * @return WmsInvPos
     */
    public WmsInvFrzPdParam addCount(BigDecimal count) {
        WmsInvPos p = new WmsInvPos();
        p.setPositionId(NumberConstants.LONG_ZERO);
        p.setCount(count);
        posCountList.add(p);
        return this;
    }

    /**
     * 添加仓位数量
     *
     * @param positionId 仓位ID
     * @param count      数量
     * @return WmsInvPos
     */
    public WmsInvFrzPdParam addCount(Long positionId, BigDecimal count) {
        WmsInvPos p = new WmsInvPos();
        p.setPositionId(positionId);
        p.setCount(count);
        posCountList.add(p);
        return this;
    }

    public String groupBySkuPdWhs() {
        return "" + this.skuPdId + this.warehouseId;
    }

    public String groupBySkuPdWhsPos(Long positionId) {
        return groupBySkuPdWhs() + positionId;
    }
}
