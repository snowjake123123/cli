package com.huake.erp.crm.vo.req.app;

import com.huake.erp.crm.vo.req.CrmBillingInfoAddVo;
import com.huake.erp.crm.vo.req.CrmConsigneeAddressVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 移动端客户修改
 *
 * @author heyangyang
 * @since 2024-01-30
 */

@Getter
@Setter
@ApiModel(value = "CrmCustomerUpdateAppVo", description = "CrmCustomerUpdateAppVo对象")
public class CrmCustomerUpdateAppVo implements Serializable {

    /**
     * 客户基本信息
     */
    @ApiModelProperty("客户基本信息")
    @NotNull(message = "{NotNull.CrmCustomerUpdateAppVo.crmCustomerBase}")
    @Valid
    private CrmCustomerBaseVo crmCustomerBase;

    /**
     * 客户详细信息
     */
    @ApiModelProperty("客户详细信息")
    @NotNull(message = "{NotNull.CrmCustomerUpdateAppVo.crmCustomerDetail}")
    @Valid
    private CrmCustomerDetailReqVo crmCustomerDetail;

    /**
     * 客户详修改信息
     */
    @ApiModelProperty("客户详修改信息")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.CrmCustomerUpdateAppVo.crmEditDataVo}")
    private CrmEditDataVo crmEditDataVo;


    /**
     * 客户联系人信息
     */
    @Valid
    @NotNull(message = "{NotNull.CrmCustomerUpdateAppVo.contactList}")
    @Size(min = 1, message = "{Size.CrmCustomerUpdateAppVo.contactList}")
    private List<SysContactVo> contactList;

    /**
     * 客户联系地址
     */
    @Valid
    private List<CrmConsigneeAddressVo> consigneeAddressList;

    /**
     * 开票信息
     */
    @Valid
    private List<CrmBillingInfoAddVo> billingInfoList;

    /**
     * 客户银行账户
     */
    @Valid
    private List<SysBankAccountVo> bankAccountList;

}
