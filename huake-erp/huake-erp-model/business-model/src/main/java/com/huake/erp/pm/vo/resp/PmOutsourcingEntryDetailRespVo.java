package com.huake.erp.pm.vo.resp;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 委外入库单详情
 *
 * @author kimi
 * @since 2025-07-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingEntryDetailRespVo", description = "委外入库单详情")
public class PmOutsourcingEntryDetailRespVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = 949602079571107637L;
    
    @ApiModelProperty("入库单基本信息")
    private PmOutsourcingEntry entry;

    @ApiModelProperty("产品信息")
    private List<PmOutsourcingEntryProduct> products;
}

