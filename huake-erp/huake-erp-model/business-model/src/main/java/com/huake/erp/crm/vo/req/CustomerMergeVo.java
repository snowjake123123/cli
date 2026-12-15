package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import com.huake.erp.crm.entity.CrmBillingInfo;
import com.huake.erp.crm.entity.CrmConsigneeAddress;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 客户合并所需数据
 *
 * @author heyangyang
 * @since 2023-01-03
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "CustomerMergeVo", description = "客户合并所需内容")
public class CustomerMergeVo implements Serializable {

    /**
     * 被合并客户id
     */
    @ApiModelProperty("被合并客户id")
    @NotNull(message = "{NotNull.CustomerMergeVo.mergedCustomerId}")
    private Long mergedCustomerId;

    /**
     * 保留客户id
     */
    @ApiModelProperty("保留客户id")
    @NotNull(message = "{NotNull.CustomerMergeVo.retainCustomerId}")
    @CustomerId
    private Long retainCustomerId;

    @ApiModelProperty("客户基本信息")
    @Valid
    private CrmCustomerBaseVo crmCustomerBase;

    @ApiModelProperty("客户详细信息")
    @Valid
    private CrmCustomerDetailReqVo crmCustomerDetail;

    /**
     * 客户联系人信息
     */
    @ApiModelProperty("客户联系人信息")
    private List<SysContactVo> crmCustomerContactVos;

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

    /**
     * 客户操作原因
     */
    @ApiModelProperty(value = "客户操作所需原因,和前端无关", hidden = true)
    @Reason
    private String reason;
}
