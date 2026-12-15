package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 生产任务单+产品vo
 *
 * @author xiaokang
 * @since 2025-05-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("生产任务单+产品vo")
public class BizProductionOrderAndProductVo extends BizProductionOrderBase {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 生产任务单产品信息
     */
    private List<BizProductionOrderProduct> products;
}
