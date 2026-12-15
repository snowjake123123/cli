package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 采购询价单查询供货商入参
 * <p>
 * selType=0 且无关键词时只查关联及相关供货商，其余查询权限范围内的供货商。
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "InqPurInquirySupplierReqVo", description = "采购询价单查询供货商入参")
public class InqPurInquirySupplierReqVo extends PageVO {
    @ApiModelProperty(value = "产品id，可空。为空或0时仅按产品名称判断相关供货商")
    private Long pdId;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "查询类型：0且无关键词时查询关联及相关供货商，其余查询全部可见供货商")
    private Integer selType;

    @ApiModelProperty(value = "产品中文名称（相关供货商-主营产品模糊匹配用；为空时按pdId取产品档案名称）")
    private String pdCnName;
}
