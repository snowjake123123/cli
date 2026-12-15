package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-13
 */

@Getter
@Setter
@ApiModel(value = "选择发票弹窗查询VO")
public class FmsInvoiceStubSelectQueryVo extends PageVO {

    @ApiModelProperty(value = "开票人筛选")
    private List<String> drawers;

    private Boolean drawerNameIsNull;

    @ApiModelProperty(value = "销售方名称筛选")
    private List<String> sellerNames;

    private Boolean sellerNameIsNull;

    @ApiModelProperty(value = "购买方名称筛选")
    private List<String> buyerNames;

    private Boolean buyerNameIsNull;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

}
