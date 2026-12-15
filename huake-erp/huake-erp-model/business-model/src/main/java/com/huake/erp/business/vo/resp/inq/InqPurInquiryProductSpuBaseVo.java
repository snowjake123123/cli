package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * InqPurInquiryProductSpuBaseVo(InqPurInquiryProductSpuBaseVo)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@ApiModel(value = "InqPurInquiryProductSpuBaseVo", description = "InqPurInquiryProductSpuBaseVo")
public class InqPurInquiryProductSpuBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "关联的销售询价主产品id")
    private Long inquiryProductId;

    @ApiModelProperty(value = "产品id（已建档产品ID，未建档则为空）")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品名称（限长50）")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文型号（限长50）")
    private String pdCnModel;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty("单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty("产品缩略图")
    private String pdMainPath;

    @ApiModelProperty("产品图片")
    private BizFileResp pdImg;

    @ApiModelProperty("客户图片")
    private BizFileResp customerImg;

    @ApiModelProperty("产品附件")
    private List<BizFileResp> attachmentFiles;

    @ApiModelProperty(value = "报价信息")
    private List<InqPurInquiryProductQuotation> quotationInfos;

    @ApiModelProperty(value = "操作标志")
    private Boolean operatorFlag = false;

    /**
     * 允许新增本人报价；来源归属可授予此能力，不授予整卡编辑。
     */
    @ApiModelProperty(value = "允许新增本人报价")
    private Boolean canAddQuotation = false;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    public Long getId() {
        return null;
    }
}
