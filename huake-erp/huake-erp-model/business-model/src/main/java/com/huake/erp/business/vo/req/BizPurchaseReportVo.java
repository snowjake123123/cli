package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;
import java.util.List;

/**
 * 采购订单分析报表统计vo
 *
 * @author lwk
 * @date 2024/10/15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizPurchaseReportVo", description = "产品采购分析报表统计vo")
public class BizPurchaseReportVo extends PageVO {
    /**
     * 产品id
     */
    @ApiModelProperty("产品spuId,查询sku使用")
    private Long pdId;
    private List<Long> pdIds;
    /**
     * 开始日期
     */
    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;
    /**
     * 结束日期
     */
    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;
    /**
     * 品牌名称
     */
    @ApiModelProperty("品牌漏斗")
    private List<Long> brandIds;

    @ApiModelProperty(value = "品牌漏斗是否包含空", hidden = true)
    private Boolean brandContainNull;
    /**
     * 品牌名称
     */
    @ApiModelProperty("供货商漏斗")
    private List<Long> supplierIds;

    @ApiModelProperty(value = "供货商漏斗是否包含空", hidden = true)
    private Boolean supplierContainNull;

    @ApiModelProperty(value = "是否组织管理员", hidden = true)
    private Boolean isOrgGeneralManager;

    @ApiModelProperty("高级搜索-产品名称")
    private String pdCnName;

    @ApiModelProperty("高级搜索-产品规格")
    private String specsCnName;

    @ApiModelProperty("高级搜索-产品型号")
    private String pdCnModel;

    @ApiModelProperty("高级搜索-供货商")
    private String supplierName;
}
