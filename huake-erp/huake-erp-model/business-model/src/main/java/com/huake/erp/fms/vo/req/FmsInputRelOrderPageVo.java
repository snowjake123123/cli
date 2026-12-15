package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-28
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel("财务-进项发票-获取关联订单查询实体类")
public class FmsInputRelOrderPageVo extends PageVO implements Serializable {


    @ApiModelProperty(value = "业务伙伴id")
    private Long businessPartnerId;

    @ApiModelProperty(value = "收款账户名（单据类型为收款认领单必填）")
    private String accountName;

    @ApiModelProperty(value = "关联单据类型")
    private Integer relOrderType;

    @ApiModelProperty(value = "制单人")
    private List<Long> creators;

    @ApiModelProperty(value = "漏斗关键字")
    private String funnelKeyword;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty("当前登录用户id")
    private Long userId;
}
