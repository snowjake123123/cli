package com.huake.erp.business.vo.req;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售订单查询类
 *
 * @author heyangyang
 * @since 2026-02-02
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class BizCommonPdIdReqVo implements Serializable {

    private Long orderId;

    private Long customerId;

    private List<Long> pdIdList;

    private Date startDate;

    private Long orgId;

}
