package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企业微信ArchiveCandidateRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ArchiveCandidateRespVo {
    /**
     * ERP档案类型，例如CUSTOMER。
     */
    @ApiModelProperty("ERP档案类型")
    private String archiveType;
    /**
     * ERP档案主键ID。
     */
    @ApiModelProperty("ERP档案ID")
    private Long archiveId;
    /**
     * 命中手机号的ERP档案联系人ID。
     */
    @ApiModelProperty("ERP档案联系人ID")
    private Long archiveContactId;
    /**
     * ERP档案编码。
     */
    @ApiModelProperty("ERP档案编码")
    private String archiveCode;
    /**
     * ERP档案名称。
     */
    @ApiModelProperty("ERP档案名称")
    private String archiveName;
    /**
     * 命中匹配所使用的手机号。
     */
    @ApiModelProperty("匹配手机号")
    private String matchedMobile;
    /**
     * 后端持久化关联时使用的标准化匹配手机号。
     */
    @ApiModelProperty("标准化匹配手机号")
    private String normalizedMatchedMobile;
    /**
     * ERP档案联系人名称。
     */
    @ApiModelProperty("ERP档案联系人名称")
    private String archiveContactName;
    /**
     * ERP档案当前分管人名称。
     */
    @ApiModelProperty("ERP档案当前分管人")
    private String ownerName;
}
