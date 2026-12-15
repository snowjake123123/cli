package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信ExternalCustomerRelationRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRelationRespVo {

    @ApiModelProperty("关联记录ID")
    private Long relationId;

    @ApiModelProperty("企微外部联系人ID")
    private Long externalCustomerId;

    @ApiModelProperty("档案类型")
    private String archiveType;

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案联系人ID")
    private Long archiveContactId;

    @ApiModelProperty("档案编码快照")
    private String archiveCode;

    @ApiModelProperty("档案名称快照")
    private String archiveName;
    
	@ApiModelProperty("档案联系人名称快照")
    private String archiveContactName;
    
	@ApiModelProperty("脱敏后的匹配手机号")
    private String matchedMobile;
    
	@ApiModelProperty("关系来源：1自动匹配、2手工关联")
    private Integer relationSource;
    
	@ApiModelProperty("是否主关联：0普通、1主关联")
    private Integer primaryStatus;
    
	@ApiModelProperty("关系状态：1有效、2已失效")
    private Integer relationStatus;
    
	@ApiModelProperty("匹配时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date matchTime;
    
	@ApiModelProperty("失效时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date invalidTime;
    
	@ApiModelProperty("通用失效原因")
    private String invalidReason;
}
