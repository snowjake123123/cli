package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 生产退料入库单-产品详情
 *
 * @author xiaokang
 * @since 2025-07-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class PmProductionReturnEntryProductVo extends PmProductionReturnEntryProduct {

    @Serial
    private static final long serialVersionUID = 3923898159209256768L;

    @ApiModelProperty("产品仓位信息")
    private List<PmProductionReturnEntryPositionSel> positionSels;

}
