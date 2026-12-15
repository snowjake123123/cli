package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmCustomerDetail;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 客户明细查询条件
 *
 * @author heyangyang
 * @since 2022-12-01
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerDetailSelVo", description = "CrmCustomerDetailSelVo对象")
public class CrmCustomerDetailSelVo extends CrmCustomerDetail implements Serializable {

    /**
     * 客户id集合
     */
    private List<Long> customerIds;

}
