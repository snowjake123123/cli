package com.huake.erp.wms.vo.resp.inv;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-09-14
 */
@Data
public class WmsInvStatsCount implements Serializable {
    @Serial
    private static final long serialVersionUID = -836147972110750898L;

    /**
     * 库存ID
     */
    private Long invId;

    /**
     * 产品skuPdId
     */
    private Long skuPdId;

    /**
     * 产品ID
     */
    private Long pdId;

    @ApiModelProperty(name = "产品编码")
    private String pdCode;

    @ApiModelProperty(name = "中文名称")
    private String pdCnName;

    @ApiModelProperty(name = "中文规格")
    private String specsCnName;

    @ApiModelProperty(name = "中文型号")
    private String pdCnModel;

    /**
     * 仓库ID
     */
    private Long warehouseId = NumberConstants.LONG_ZERO;
    private Integer warehouseType;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * 仓位
     */
    private Long positionId = NumberConstants.LONG_ZERO;

    /**
     * 仓位编码
     */
    private String positionCode;

    /**
     * 库存数量
     */
    private BigDecimal invCount = BigDecimal.ZERO;

    /**
     * 可用数量
     */
    private BigDecimal avlCount = BigDecimal.ZERO;

    /**
     * 冻结数量
     */
    private BigDecimal frzCount = BigDecimal.ZERO;
    /**
     * 锁定数量
     */
    private BigDecimal lockCount = BigDecimal.ZERO;

    /**
     * 库存ID集合 - 按产品、产品+仓库，分组时，多库存ID
     */
    private List<Long> invIdList;

    /**
     * 仓库ID集合 - 按产品、产品+仓库，分组时，多库存ID
     */
    private List<Long> warehouseIdList;

    /**
     * 仓位ID集合 - 按产品、产品+仓库，分组时，多库存ID
     */
    private List<Long> positionIdList;

    public String groupBySkuPdWhs() {
        return "" + this.skuPdId + this.warehouseId;
    }

    public String groupBySkuPdWhsPos() {
        return "" + this.skuPdId + this.warehouseId + this.positionId;
    }

    public String groupByWhsTypeSkuPd() {
        return "" + warehouseType + skuPdId;
    }
}
