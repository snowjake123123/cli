package com.huake.erp.wms.vo.resp.entry;

import com.huake.erp.business.entity.BizInventoryReminderOrder;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 入库提醒单+产品vo
 *
 * @author xiaokang
 * @since 2025-05-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("入库提醒单+产品vo")
public class BizInventoryReminderAndProductVo extends BizInventoryReminderOrder {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 入库提醒单产品信息
     */
    private List<BizInventoryReminderProduct> products;
}
