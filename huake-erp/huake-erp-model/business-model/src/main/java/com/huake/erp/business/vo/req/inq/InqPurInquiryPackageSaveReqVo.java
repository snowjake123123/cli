package com.huake.erp.business.vo.req.inq;

import com.huake.erp.product.entity.PdPackage;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 采购询价单包装信息保存请求参数
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Setter
@Getter
@ToString
@ApiModel("采购询价单包装信息保存请求参数")
public class InqPurInquiryPackageSaveReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "采购询价单ID", required = true)
    @NotNull(message = "{NotNull.InqPurInquiryPackageSaveReqVo.purInquiryId}")
    private Long purInquiryId;

    @ApiModelProperty(value = "报价信息ID", required = true)
    @NotNull(message = "{NotNull.InqPurInquiryPackageSaveReqVo.quotationPdId}")
    private Long quotationId;

    @ApiModelProperty(value = "包装信息列表（产品档案pd_package结构）")
    private List<PdPackage> packageList;
}
