package com.huake.erp.business.vo.req.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 销售询价单新增产品信息
 *
 * @author heyangyang
 * @since 2026-01-10
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "InqSaleInquiryProductSpuVo", description = "销售询价产品SPU请求VO")
public class InqSaleInquiryProductSpuVo implements Serializable {

    /**
     * 已有普通产品卡主键，新增由服务端生成。
     */
    @ApiModelProperty(value = "已有普通产品卡主键，新增由服务端生成")
    private Long inquiryProductId;

    /**
     * 销售归属，由服务端设置。
     */
    @JsonIgnore
    private Long saleInquiryId;

    /**
     * 采购归属，由服务端设置。
     */
    @JsonIgnore
    private Long purInquiryId;

    /**
     * 产品档案主键，未建档为空。
     */
    @ApiModelProperty(value = "产品档案主键，未建档为空")
    private Long pdId;

    /**
     * 产品编码。
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 中文名称。
     */
    @ApiModelProperty(value = "中文名称")
    private String pdCnName;

    /**
     * 中文型号。
     */
    @ApiModelProperty(value = "中文型号")
    private String pdCnModel;

    /**
     * 中文规格。
     */
    @ApiModelProperty(value = "中文规格")
    private String specsCnName;

    /**
     * 计量单位中文名。
     */
    @ApiModelProperty(value = "计量单位中文名")
    private String meterUnitName;

    /**
     * 计量单位英文名。
     */
    @ApiModelProperty(value = "计量单位英文名")
    private String meterUnitEnName;

    /**
     * 计量单位符号。
     */
    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    /**
     * 销售备注。
     */
    @ApiModelProperty(value = "销售备注")
    private String saleRemark;

    /**
     * 报价状态，由服务端设置。
     */
    @JsonIgnore
    private Integer isQuoted;

    /**
     * 询价状态，由服务端设置。
     */
    @JsonIgnore
    private Boolean isInquired;

    /**
     * 合并标记，由服务端设置。
     */
    @JsonIgnore
    private Integer mergeFlag;

    /**
     * 销售干预标记，由服务端设置。
     */
    @JsonIgnore
    private Integer saleIntervened;

    /**
     * 组织归属，由服务端设置。
     */
    @JsonIgnore
    private Long orgId;

    /**
     * 租户归属，由服务端设置。
     */
    @JsonIgnore
    private Long tenantId;


    /**
     * 产品需求数量，已有数量以真实主键核验归属。
     */
    @ApiModelProperty("单位以及数量集合")
    private List<InqSaleInquiryPdCount> pdCountList;


    @ApiModelProperty("上传的附件以及正文附件处理")
    private BizFileReq fileAttachment;

    @ApiModelProperty("产品图片")
    private BizFileReq pdImgFileReq;

    @ApiModelProperty("客户图片")
    private BizFileReq customerImgFileReq;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("报价产品集合")
    private List<InqSaleInquiryProductQuotationReqVo> procutQuotationList;

    @ApiModelProperty("推荐产品集合")
    private List<InqSaleInquiryRecommendReqVo> recommendQuotationList;

}
