package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.List;
import java.util.Set;

/**
 * 采购询价单产品查询入参
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "InqPurInquiryProductQueryVo", description = "采购询价单产品查询入参")
public class InqPurInquiryProductQueryVo extends PageVO {
    @ApiModelProperty(value = "询价单id")
    private Long inquiryId;
    
    @ApiModelProperty(value = "询价单产品ids", hidden = true)
    private Set<Long> inquiryProductIds;
    
    @ApiModelProperty(value = "可查看用户ids, 空值表示全部可见", hidden = true)
    private Set<Long> seeUserIds;
    /**
     * 创建时间排序
     */
    @ApiModelProperty(value = "创建时间排序")
    private String createDateSort;
    /**
     * 报价状态漏斗（0：未报价，1：部分报价，2：已报价）
     */
    @ApiModelProperty(value = "报价状态漏斗（-1: 全部 0：待报价，1：已报价，2：已失效））")
    private List<Integer> quotationStatus;
    
    @ApiModelProperty(value = "是否报价", hidden = true)
    private Boolean isQuota;
}
