package com.huake.erp.crm.vo.resp.app;

import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.product.entity.ProductMainIndustry;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 客户详情数据调整
 *
 * @author heyangyang
 * @since 2024-01-31
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerDetailAppRespVo", description = "移动端客户详情返回")
public class CrmCustomerDetailAppRespVo extends CrmCustomerDetail implements Serializable {

    /**
     * 主营行业集合
     */
    @ApiModelProperty("主营行业集合")
    private List<ProductMainIndustry> industryList;

    /**
     * 证件类型名称0
     */
    @ApiModelProperty("证件类型名称")
    private String certificatesTypeName;

    /**
     * 常用港口名称
     */
    @ApiModelProperty("常用港口名称")
    private String harboursName;

}
