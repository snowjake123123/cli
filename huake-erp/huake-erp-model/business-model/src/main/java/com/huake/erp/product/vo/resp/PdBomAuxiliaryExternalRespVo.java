package com.huake.erp.product.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 生产任务单BOM清单物料信息获取
 *
 * @author heyangyang
 * @since 2025-07-03
 */

@Getter
@Setter
public class PdBomAuxiliaryExternalRespVo extends BizCommonSkuSnapshotVo implements Serializable {

    @ApiModelProperty(value = "bom主键id")
    @TableField("bom_id")
    private Long bomId;

    @ApiModelProperty(value = "bom编码")
    private String bomCode;

    @ApiModelProperty(value = "bom版本号")
    private String bomVersion;

    @ApiModelProperty(value = "用量信息")
    private BigDecimal usage;

    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    @ApiModelProperty("入库单价")
    private BigDecimal entryUnitPrice;

}
