package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * APP采购询价保存专用契约，服务器身份不从请求实体复制。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "APP采购询价保存资料")
public class InqPurInquiryAppProductSaveVo {

    /**
     * 主键id。
     */
    @ApiModelProperty(value = "主键id")
    private Long inquiryProductId;

    /**
     * 产品id（已建档产品ID，未建档则为空）。
     */
    @ApiModelProperty(value = "产品id（已建档产品ID，未建档则为空）")
    private Long pdId;

    /**
     * 产品编码。
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 产品名称（限长50）。
     */
    @ApiModelProperty(value = "产品名称（限长50）")
    private String pdCnName;

    /**
     * 产品中文型号（限长50）。
     */
    @ApiModelProperty(value = "产品中文型号（限长50）")
    private String pdCnModel;

    /**
     * 产品中文规格。
     */
    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    /**
     * 计量单位中文名称。
     */
    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    /**
     * 计量单位英文名称。
     */
    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    /**
     * 单位符号。
     */
    @ApiModelProperty(value = "单位符号")
    private String meterUnitSymbol;

    /**
     * 销售备注（限长300）。
     */
    @ApiModelProperty(value = "销售备注（限长300）")
    private String saleRemark;

    /**
     * 产品文件增量。
     */
    @ApiModelProperty(value = "产品文件增量")
    private List<BizFileReq> fileReq;

    /**
     * 新增本人报价。
     */
    @ApiModelProperty(value = "新增本人报价")
    private List<InqPurInquiryAppProductQuotationSaveVo> addQuotationList;

    /**
     * 修改本人报价。
     */
    @ApiModelProperty(value = "修改本人报价")
    private List<InqPurInquiryAppProductQuotationSaveVo> updateQuotationList;

    /**
     * 删除报价主键。
     */
    @ApiModelProperty(value = "删除报价主键")
    private List<Long> deleteQuotationIdList;

    /**
     * 修改推荐产品。
     */
    @ApiModelProperty(value = "修改推荐产品")
    private List<InqPurInquiryAppProductSpuRecommendSaveVo> updateRecommendList;

    /**
     * 新增推荐产品。
     */
    @ApiModelProperty(value = "新增推荐产品")
    private List<InqPurInquiryAppProductSpuRecommendSaveVo> addRecommendList;

    /**
     * 删除推荐产品主键。
     */
    @ApiModelProperty(value = "删除推荐产品主键")
    private List<Long> deleteRecommendIdList;
}
