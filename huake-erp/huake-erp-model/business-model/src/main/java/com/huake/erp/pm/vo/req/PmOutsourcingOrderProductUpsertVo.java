package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外订单-产品信息
 *
 * @author heyangyang
 * @since 2025-08-06
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
public class PmOutsourcingOrderProductUpsertVo extends PmOutsourcingOrderProduct implements Serializable {
}
