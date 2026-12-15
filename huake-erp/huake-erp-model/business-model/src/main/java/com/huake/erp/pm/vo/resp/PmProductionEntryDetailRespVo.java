package com.huake.erp.pm.vo.resp;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 生产入库单详情
 *
 * @author kimi
 * @since 2025-07-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmProductionEntryDetailRespVo", description = "生产入库单详情")
public class PmProductionEntryDetailRespVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = 949602079571107637L;
    
    @ApiModelProperty("入库单基本信息")
    private PmProductionEntry entry;

    @ApiModelProperty("产品信息")
    private List<PmProductionEntryProduct> products;
}

