package com.huake.erp.pm.vo.resp;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 生产退料入库单详情
 *
 * @author xiaokang
 * @since 2025-07-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmProductionReturnEntryDetailVo", description = "生产退料入库单详情")
public class PmProductionReturnEntryDetailVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = 949602079571107637L;
    
    @ApiModelProperty("生产退料入库单基本信息")
    private PmProductionReturnEntryVo entry;

    @ApiModelProperty("产品信息")
    private List<PmProductionReturnEntryProduct> products;
}

