package com.huake.erp.product.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductSalesAnalysisReqVo", description = "产品销量分析报表筛选条件")
public class ProductSalesAnalysisReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 320626948516864131L;

    /**
     * 销售订单时间开始
     */
    @ApiModelProperty("时间筛选开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateBegin;

    /**
     * 销售订单时间结束
     */
    @ApiModelProperty("时间筛选结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDateEnd;

    /**
     * 品牌ID集合
     */
    @ApiModelProperty("品牌ID集合")
    private List<Long> brandIds;

    /**
     * 包含品牌名称NULL【中文】
     */
    @ApiModelProperty("包含品牌名称NULL【中文】")
    private Integer containBrandNameCnNull;

    /**
     * 产品ID集
     */
    @ApiModelProperty("产品ID集")
    private List<Long> pdIds;
    // 销售次数、销售数量、销售金额、销售客户数、
    // 报价次数、报价数量、报价金额、报价客户数、报价转化率、
    // 平均销售数量、平均销售单价、利润率 增加排序
    @ApiModelProperty("销售次数排序 0降序 1升序")
    private Integer saleNumberSort;
    
    @ApiModelProperty("销售数量排序 0降序 1升序")
    private Integer saleQuantitySort;
    
    @ApiModelProperty("销售金额排序 0降序 1升序")
    private Integer saleAmountSort;
    
    @ApiModelProperty("销售客户数排序 0降序 1升序")
    private Integer saleCustomerNumberSort;
    
    @ApiModelProperty("报价次数排序 0降序 1升序")
    private Integer quoteNumberSort;
    
    @ApiModelProperty("报价数量排序 0降序 1升序")
    private Integer quoteQuantitySort;
    
    @ApiModelProperty("报价金额排序 0降序 1升序")
    private Integer quoteAmountSort;
    
    @ApiModelProperty("报价客户数排序 0降序 1升序")
    private Integer quoteCustomerNumberSort;
    
    @ApiModelProperty("报价转化率排序 0降序 1升序")
    private Integer quoteConversionRateSort;
    
    @ApiModelProperty("平均销售数量排序 0降序 1升序")
    private Integer averageSaleQuantitySort;
    
    @ApiModelProperty("平均销售单价排序 0降序 1升序")
    private Integer averageSalePriceSort;
    
    @ApiModelProperty("利润率排序 0降序 1升序")
    private Integer profitRateSort;

    // ========== 高级查询条件 ==========

    @ApiModelProperty("产品名称（模糊查询）")
    private String pdCnName;

    @ApiModelProperty("产品规格（模糊查询）")
    private String specsCnName;

    @ApiModelProperty("产品型号（模糊查询）")
    private String pdCnModel;

    @ApiModelProperty("供货商名称（模糊查询）")
    private String supplierName;
}
