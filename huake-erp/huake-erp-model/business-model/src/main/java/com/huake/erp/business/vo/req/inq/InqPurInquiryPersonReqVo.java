package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.List;

/**
 * 采购询价单修改参与人、产品分配入参
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "InqPurInquiryPersonReqVo", description = "采购询价单修改参与人、产品分配入参")
public class InqPurInquiryPersonReqVo extends PageVO {
    @ApiModelProperty(value = "销售询价单id")
    private Long saleInquiryId;
    
    @ApiModelProperty(value = "采购询价单id")
    private Long purInquiryId;
    
    @ApiModelProperty(value = "询价产品ids")
    private List<Long> inquiryProductIds;
    
    @ApiModelProperty(value = "用户ids:负责人、参与人")
    private List<Long> userIds;
    
    @ApiModelProperty(value = "是否默认查看未分配")
    private Boolean isSeeUnAssign;
    
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
