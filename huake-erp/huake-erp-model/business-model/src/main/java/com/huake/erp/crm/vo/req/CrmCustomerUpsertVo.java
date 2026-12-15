package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 客户新增
 *
 * @author heyangyang
 * @since 2022-11-30
 */

@Getter
@Setter
@ToString
@ApiModel(value = "CrmCustomerInsertVo", description = "CrmCustomerInsertVo对象")
public class CrmCustomerUpsertVo implements Serializable {

    /**
     * 客户基本信息
     */
    @ApiModelProperty("客户基本信息")
    @NotNull(message = "{NotNull.CrmCustomerUpsertVo.crmCustomerBase}")
    @Valid
    private CrmCustomerBaseVo crmCustomerBase;

    /**
     * 客户详细信息
     */
    @ApiModelProperty("客户详细信息")
    @NotNull(message = "{NotNull.CrmCustomerUpsertVo.crmCustomerDetail}")
    @Valid
    private CrmCustomerDetailReqVo crmCustomerDetail;

    /**
     * 客户联系人信息
     */
    @Valid
    @NotNull(message = "{NotNull.CrmCustomerUpsertVo.contactList}")
    @Size(min = 1, message = "{Size.CrmCustomerUpsertVo.contactList}")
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

    @ApiModelProperty("客户详修改信息")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.CrmCustomerUpsertVo.crmEditDataVo}")
    private CrmEditDataVo crmEditDataVo;

    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;
}
