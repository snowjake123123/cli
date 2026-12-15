package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.model.base.annotation.EditBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 客户详情页数据返回接口
 *
 * @author heyangyang
 * @since 2022-12-01
 */
@Setter
@Getter
@ToString
@ApiModel(value = "客户详情页数据返回")
@NoArgsConstructor
public class CrmCustomerVo implements EditBase {
    @Serial
    private static final long serialVersionUID = -7594403046048776281L;

    @ApiModelProperty(value = "客户基本信息")
    private CrmCustomerRespBaseVo crmCustomerBase;

    @ApiModelProperty("客户明细信息")
    private CrmCustomerDetailRespVo crmCustomerDetail;

    @ApiModelProperty("客户分管人信息")
    private List<CrmChargeUserVo> crmChargeUsers;

    /**
     * 客户标签集合
     */
    @ApiModelProperty("客户标签集合")
    private List<CrmCustomerTag> customerTags;
    /**
     * @return 填充主键
     */
    @Override
    public Long getMId() {
        return crmCustomerBase.getCustomerId();
    }

}
