package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 采购询价单快捷建档请求VO
 *
 * @author 杨海生
 * @since 2026-01-12
 */
@Data
@ApiModel(value = "InqProductQuickCreateReqVo", description = "采购询价单快捷建档请求VO")
public class  InqProductQuickCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "采购询价单ID", required = true)
    @NotNull(message = "{NotNull.InqProductQuickCreateReqVo.purInquiryId}")
    private Long purInquiryId;

    @ApiModelProperty(value = "询价产品ID（销售询价产品或推荐产品ID；手动新增单未保存普通卡可为空）")
    private Long inquiryProductId;

    @ApiModelProperty(value = "是否为推荐产品")
    private Boolean isRecommend = false;

    @ApiModelProperty(value = "建档后是否直接引用")
    private Boolean isDirectlyReference = true;

    @ApiModelProperty(value = "产品名称", required = true)
    @NotBlank(message = "{NotBlank.InqProductQuickCreateReqVo.pdCnName}")
    private String pdCnName;

    @ApiModelProperty(value = "产品规格")
    @NotBlank(message = "{NotBlank.InqProductQuickCreateReqVo.specsCnName}")
    private String specsCnName;

    @ApiModelProperty(value = "产品型号")
    @NotBlank(message = "{NotBlank.InqProductQuickCreateReqVo.pdCnModel}")
    private String pdCnModel;

    @ApiModelProperty(value = "计量单位")
    @NotBlank(message = "{NotBlank.InqProductQuickCreateReqVo.meterUnitName}")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "产品分类ID列表")
    private List<Long> categoryIds;

    @ApiModelProperty(value = "文件信息（图片等）")
    private List<BizFileReq> fileReq = new ArrayList<>();

    @ApiModelProperty(value = "是否强制建档（疑似重复时用户选择\"否\"继续建档）")
    private Boolean forceCreate = false;
}
