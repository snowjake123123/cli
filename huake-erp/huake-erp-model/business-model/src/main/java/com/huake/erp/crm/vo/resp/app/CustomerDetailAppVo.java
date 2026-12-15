package com.huake.erp.crm.vo.resp.app;

import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerRespBaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 客户详情
 *
 * @author heyangyang
 * @since 2024-01-31
 */

@Setter
@Getter
@ToString
@ApiModel(value = "CustomerDetailAppVo", description = "客户详情页数据返回")
@NoArgsConstructor
public class CustomerDetailAppVo implements Serializable {


    @ApiModelProperty(value = "客户基本信息")
    private CrmCustomerRespBaseVo crmCustomerBase;

    @ApiModelProperty("客户明细信息")
    private CrmCustomerDetailAppRespVo crmCustomerDetail;

    @ApiModelProperty("客户分管人信息")
    private List<CrmChargeUserVo> crmChargeUsers;


}
