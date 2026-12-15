package com.huake.erp.business.vo.resp;

import com.huake.erp.crm.entity.CrmChargeUser;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 移除多余库存处理
 *
 * @author heyangyang
 * @since 2023-11-01
 */
@Getter
@Setter
public class CrmRemovalExcessStorageCapacityRespVo implements Serializable {

    /**
     * 客户id
     */
    private Long customerId;

    /**
     * 客户编码
     */
    private String customerCode;

    /**
     * 联系时间
     */
    private Date contactTime;

    /**
     * 成交状态(字典值 sys_dict_data)
     */
    private String dealStatus;

    /**
     * 分管人信息
     */
    private List<CrmChargeUser> chargeUserList;

}
