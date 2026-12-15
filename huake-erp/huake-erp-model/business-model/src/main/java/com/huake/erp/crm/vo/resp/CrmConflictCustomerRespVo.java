package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmBillingInfo;
import com.huake.erp.crm.entity.CrmConsigneeAddress;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 差异化客户信息
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "差异化客户信息")
public class CrmConflictCustomerRespVo extends CrmCustomerBase implements Serializable {

    /**
     * 客户明细
     */
    @ApiModelProperty(value = "客户明细")
    private CrmCustomerDetailRespVo crmCustomerDetailRespVo;

    /**
     * 客户分管人信息
     */
    @ApiModelProperty("客户分管人信息")
    private List<CrmChargeUserVo> crmChargeUsers;

    /**
     * 客户联系人
     */
    @ApiModelProperty(value = "联系人")
    private List<SysContactVo> crmContacts;

    /**
     * 客户联系地址
     */
    @ApiModelProperty(value = "收件地址")
    private List<CrmConsigneeAddress> crmConsigneeAddresses;

    /**
     * 开票信息
     */
    @ApiModelProperty(value = "开票信息")
    private List<CrmBillingInfo> crmBillingInfos;

    /**
     * 客户银行账户
     */
    @ApiModelProperty(value = "银行账户")
    private List<SysBankAccount> crmBankAccounts;

}
