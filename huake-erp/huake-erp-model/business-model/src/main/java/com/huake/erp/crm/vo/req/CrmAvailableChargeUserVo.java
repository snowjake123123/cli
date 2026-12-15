package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmChargeUser;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 分管人判断请求参数调整
 *
 * @author heyangyang
 * @since 2023-11-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmAvailableChargeUserVo")
public class CrmAvailableChargeUserVo implements Serializable {
    /**
     * 客户id
     */
    Long customerId;

    /**
     * 用户id集合
     */
    List<CrmChargeUser> users;
}
