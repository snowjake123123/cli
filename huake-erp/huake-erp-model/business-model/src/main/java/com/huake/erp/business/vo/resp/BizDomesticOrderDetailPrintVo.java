package com.huake.erp.business.vo.resp;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 内销订单打印模板数据
 *
 * @author heyangyang
 * @since 2024-06-13
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class BizDomesticOrderDetailPrintVo extends BizDomesticOrderDetailVo implements Serializable {

    /**
     * 其他信息
     */
    private BizDomesticOrderDetailOtherPrintVo otherInfo;

}
