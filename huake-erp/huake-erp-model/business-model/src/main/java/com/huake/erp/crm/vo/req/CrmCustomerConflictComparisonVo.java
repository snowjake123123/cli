package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.model.system.entity.SysContact;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 冲突数据查询数据判断
 *
 * @author heyangyang
 * @since 2023-01-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class CrmCustomerConflictComparisonVo extends CrmCustomerBase implements Serializable {

    /**
     * 客户详细信息
     */
    private CrmCustomerDetail detail;

    /**
     * 联系人信息
     */
    private List<SysContact> contacts;

}
