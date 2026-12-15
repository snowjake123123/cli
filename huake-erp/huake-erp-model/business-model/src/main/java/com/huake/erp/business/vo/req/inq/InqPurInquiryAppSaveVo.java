package com.huake.erp.business.vo.req.inq;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 采购询价申请保存VO采购询价单保存入参
 *
 * @author kimi
 * @since 2026-06-18
 **/
@Data
@ApiModel(value = "InqPurInquiryAppSaveVo", description = "采购询价申请保存VO采购询价单保存入参")
public class InqPurInquiryAppSaveVo implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 首次新增可指定单据编号；空白时按采购询价编码规则生成，编辑不处理。
     */
    @ApiModelProperty(value = "首次新增的可选单据编号；编辑不处理")
    private String sheetCode;

    /**
     * 首次新增的单据日期，默认上海当天；编辑不处理。
     */
    @ApiModelProperty(value = "首次新增的单据日期；编辑不处理")
    private LocalDate sheetDate;

    /**
     * 新增时为制单人；编辑时仅手动新增单支持变更，校验组织、状态和层级权限。
     */
    @ApiModelProperty(value = "制单人；编辑时仅手动新增单支持修改")
    private Long preparedBy;

    /**
     * 编辑时的参与人变更；首次新增不接受。
     */
    @ApiModelProperty(value = "参与人保存")
    private InqPurInquiryPersonReqVo personReqVo;

    /**
     * 编辑手动新增单时显式删除的普通产品卡主键，最多200个，不得重复或与本次修改卡片重叠。
     * 首次新增及销售生成单不接受非空删除列表；未传卡片不表示删除。
     */
    @ApiModelProperty(value = "仅编辑手动新增单：待删除普通产品卡主键；非档案ID，未传或空数组不删除")
    @Size(max = 200)
    private List<@NotNull Long> deleteProductIds;

    /**
     * 编辑手动新增单时新增的普通产品卡，可携带初始报价及附件；不传产品卡或报价主键。
     * 首次新增仍使用 productReqVoList，销售生成单不接受新增普通卡。
     */
    @ApiModelProperty(value = "仅编辑手动新增单：新增普通产品卡，支持初始报价及附件，主键由服务端生成")
    @Size(max = 200)
    private List<@NotNull @Valid InqPurInquiryAppProductSaveVo> addProductList;

    /**
     * 产品卡及报价变更；首次新增兼容旧 products 字段。
     */
    @ApiModelProperty(value = "询价产品")
    @JsonAlias("products")
    @Size(max = 200)
    private List<@NotNull @Valid InqPurInquiryAppProductSaveVo> productReqVoList;


    /**
     * APP采购询价保存专用契约，服务器身份不从请求实体复制。
     *
     * @author kimi0614
     * @since 2026-10-22
     */
    @Getter
    @Setter
    @ApiModel(description = "APP采购询价保存资料")
    public static class InqPurInquiryAppProductSaveVo {

        /**
         * 主键id。
         */
        @ApiModelProperty(value = "主键id")
        private Long inquiryProductId;

        /**
         * 产品档案ID；手动新增单编辑传入不同的有效ID表示换产品，已建档资料不允许直接改写。
         */
        @ApiModelProperty(value = "产品档案ID；手动单编辑传不同ID换产品，未传或相同ID不替换")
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
         * 新产品卡的附件；首次新增及编辑 addProductList 由服务端设置对象主键和类型。
         */
        @ApiModelProperty(value = "新产品卡附件；首次新增或 addProductList 使用")
        private BizFileReq fileAttachment;

        /**
         * 新产品卡的图片；兼容 PC 新增协议，APP 新增卡也可使用。
         */
        @ApiModelProperty(value = "新产品卡图片；已有卡编辑使用fileReq")
        private BizFileReq pdImgFileReq;

        /**
         * 新产品卡的客户图片；首次新增或 addProductList 由服务端关联产品卡。
         */
        @ApiModelProperty(value = "新产品卡客户图片；首次新增或 addProductList 使用")
        private BizFileReq customerImgFileReq;

        /**
         * 新增本人报价。
         */
        @ApiModelProperty(value = "新增本人报价")
        @JsonAlias("quotationInfos")
        @Size(max = 200)
        private List<@NotNull @Valid InqPurInquiryAppProductQuotationSaveVo> addQuotationList;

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

    /**
     * APP采购询价保存专用契约，服务器身份不从请求实体复制。
     *
     * @author kimi0614
     * @since 2026-10-22
     */
    @Getter
    @Setter
    @ApiModel(description = "APP采购询价保存资料")
    public static class InqPurInquiryAppProductSpuRecommendSaveVo {

        /**
         * 主键id。
         */
        @ApiModelProperty(value = "主键id")
        private Long id;

        /**
         * 采购/销售询价单id。
         */
        @JsonIgnore
        private Long inquiryId;

        /**
         * 关联的销售询价主产品id。
         */
        @ApiModelProperty(value = "关联的销售询价主产品id")
        private Long inquiryProductId;

        /**
         * 是否报价（0：未报价，1：已报价）。
         */
        @JsonIgnore
        private Integer isQuoted;

        /**
         * 组织id。
         */
        @JsonIgnore
        private Long orgId;

        /**
         * 租户id。
         */
        @JsonIgnore
        private Long tenantId;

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
    }

    /**
     * APP采购询价保存专用契约，服务器身份不从请求实体复制。
     *
     * @author kimi0614
     * @since 2026-10-22
     */
    @Getter
    @Setter
    @ApiModel(description = "APP采购询价保存资料")
    public static class InqPurInquiryAppProductQuotationSaveVo {

        /**
         * 主键id。
         */
        @ApiModelProperty(value = "主键id")
        private Long id;

        /**
         * 采购询价单id。
         */
        @JsonIgnore
        private Long inquiryId;

        /**
         * 询价/推荐产品id。
         */
        @JsonIgnore
        private Long pdInfoId;

        /**
         * 报价产品类型（0：询价产品，1：推荐产品）。
         */
        @JsonIgnore
        private Integer spuPdType;

        /**
         * 是否报价（0：未报价，1：已报价）。
         */
        @JsonIgnore
        private Integer isQuoted;

        /**
         * 组织id。
         */
        @JsonIgnore
        private Long orgId;

        /**
         * 租户id。
         */
        @JsonIgnore
        private Long tenantId;

        /**
         * 采购报价人ID。
         */
        @JsonIgnore
        private Long purchaseQuoterId;

        /**
         * 采购报价人名称。
         */
        @JsonIgnore
        private String purchaseQuoterName;

        /**
         * 供货商id。
         */
        @ApiModelProperty(value = "供货商id")
        private Long supplierId;

        /**
         * 供货商编码。
         */
        @ApiModelProperty(value = "供货商编码")
        private String supplierCode;

        /**
         * 供货商名称。
         */
        @ApiModelProperty(value = "供货商名称")
        private String supplierName;

        /**
         * sku产品id。
         */
        @ApiModelProperty(value = "sku产品id")
        private Long skuPdId;

        /**
         * SKU编码。
         */
        @ApiModelProperty(value = "SKU编码")
        private String skuPdCode;

        /**
         * 产品数量。
         */
        @ApiModelProperty(value = "产品数量")
        private BigDecimal pdNumber;

        /**
         * 计量单位名称。
         */
        @ApiModelProperty(value = "计量单位名称")
        private String meterUnitName;

        /**
         * 销售指导价。
         */
        @ApiModelProperty(value = "销售指导价")
        private BigDecimal saleGuidancePrice;

        /**
         * 采购指导价。
         */
        @ApiModelProperty(value = "采购指导价")
        private BigDecimal purchaseGuidancePrice;

        /**
         * 报价有效期。
         */
        @ApiModelProperty(value = "报价有效期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date quotationValidity;

        /**
         * 交货周期(天)。
         */
        @ApiModelProperty(value = "交货周期(天)")
        private Integer deliveryCycle;

        /**
         * 工厂货号。
         */
        @ApiModelProperty(value = "工厂货号")
        private String factoryProductNo;

        /**
         * 采购备注。
         */
        @ApiModelProperty(value = "采购备注")
        private String purchaseRemark;

        /**
         * 毛利率。
         */
        @ApiModelProperty(value = "毛利率")
        private BigDecimal grossMargin;

        /**
         * 阶梯价格。
         */
        @ApiModelProperty(value = "阶梯价格")
        private List<@NotNull @Valid PdPriceSku> ladderList;

        /**
         * 包装资料。
         */
        @ApiModelProperty(value = "包装资料")
        private List<@NotNull @Valid PdPackage> packageList;

        /**
         * 本报价行附件增量，归属由服务端报价身份确定。
         */
        @ApiModelProperty("本报价行附件增量")
        @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
        private List<@NotNull @Valid BizFileReq> fileReq;
    }
}
