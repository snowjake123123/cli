package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务伙伴分页查询响应VO
 * 业务伙伴包括供货商、承运商、服务商
 *
 * @author kimi
 * @since 2026-06-15
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BpPartnerPageVo", description = "业务伙伴分页查询响应VO")
public class BpPartnerPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("业务伙伴ID")
    private Long partnerId;

    @ApiModelProperty("业务伙伴类型：1供货商 2承运商 3服务商")
    private Integer partnerType;

    @ApiModelProperty("业务伙伴类型名称")
    private String partnerTypeName;

    @ApiModelProperty("业务伙伴编码")
    private String partnerCode;

    @ApiModelProperty("业务伙伴名称")
    private String partnerName;

    @ApiModelProperty("业务伙伴简称")
    private String partnerShortName;

    @ApiModelProperty("业务伙伴等级")
    private Integer partnerLevel;

}
