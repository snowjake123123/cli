package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 进项发票-发票存根选择查询入参
 * （对应销项 FmsInvoiceStubSelectQueryVo；筛选值为名称字符串，
 *  注意：销项版本的 drawers/sellerNames/buyerNames 为 List&lt;Long&gt;，与名称字符串列不匹配，此处已修正为 List&lt;String&gt;）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票-发票存根选择查询入参")
public class FmsInvoiceStubInputSelectQueryVo extends PageVO {

    @ApiModelProperty("开票人名称筛选")
    private List<String> drawers;

    private Boolean drawerNameIsNull;

    @ApiModelProperty("销售方名称筛选")
    private List<String> sellerNames;

    private Boolean sellerNameIsNull;

    @ApiModelProperty("购买方名称筛选")
    private List<String> buyerNames;

    private Boolean buyerNameIsNull;

    @ApiModelProperty("组织id")
    private Long orgId;
}
