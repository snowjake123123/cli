package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 公章管理响应
 *
 * @author kimi
 * @since 2025-08-04
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "SysOrganizationSealRespVo", description = "公章管理响应")
public class SysOrganizationSealRespVo implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 公章文件
     */
    @ApiModelProperty("公章")
    private Long officialSeal;
    
    @ApiModelProperty("组织编号")
    private String orgCode;
    /**
     * 合同专用章
     */
    @ApiModelProperty("合同专用章")
    private Long contractualOfficialSeal;
    
    @ApiModelProperty("财务专用章")
    private Long financialSeal;

    private Long officialSealRelatedId;

    private Long contractualOfficialSealRelatedId;
    private Long financialSealRelatedId;

    @ApiModelProperty("自定义章一")
    private Long customSeal1;
    
    @ApiModelProperty("自定义章二")
    private Long customSeal2;
    
    @ApiModelProperty("自定义章三")
    private Long customSeal3;

    private Long customSeal1RelatedId;
    private Long customSeal2RelatedId;
    private Long customSeal3RelatedId;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("附件信息")
    private List<BizFileRespVo> fileResp;
}
