package com.huake.erp.business.vo.req.inq;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * 采购询价单导出 - 入参
 *
 * @author kimi
 * @since 2026-01-20
 **/
@Data
@ApiModel(value = "InqPurInquiryExportReq", description = "采购询价单导出 - 入参")
public class InqPurInquiryExportReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 4928838570687276070L;
    
    @ApiModelProperty(value = "询价单id")
    private Long inquiryId;
    
    @ApiModelProperty(value = "是否全部")
    private Boolean searchAll;
    
    @ApiModelProperty(value = "可查看用户ids, 空值表示全部可见", hidden = true)
    private Set<Long> seeUserIds;
    
    @ApiModelProperty(value = "询价产品ids")
    private Set<Long> inquiryProductIds;
}
