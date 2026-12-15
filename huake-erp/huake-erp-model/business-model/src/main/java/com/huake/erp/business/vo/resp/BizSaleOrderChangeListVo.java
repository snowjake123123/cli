package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 销售变更单列表响应 VO
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Getter
@Setter
@ToString
@ApiModel("销售变更单列表响应")
public class BizSaleOrderChangeListVo extends BizSaleOrderChange {

    @Serial
    private static final long serialVersionUID = 1L;

}
