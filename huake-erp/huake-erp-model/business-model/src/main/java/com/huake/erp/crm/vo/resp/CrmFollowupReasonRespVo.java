package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 一个待跟进原因类别及当前可见人员明细。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowupReasonRespVo", description = "待跟进原因分组")
public class CrmFollowupReasonRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 五类原因编码。
     */
    @ApiModelProperty("原因类别编码")
    private Integer reasonType;

    /**
     * 当前语言下的原因名称；期限原因统一为强开规则文案，天数沿用配置。
     */
    @ApiModelProperty("原因类别名称")
    private String reasonName;

    /**
     * 团队范围内可确认的来源记录总数。
     */
    @ApiModelProperty("当前有效来源记录数")
    private Long recordCount;

    /**
     * true 表示原因来自无法定位具体来源的旧标记。
     */
    @ApiModelProperty("是否仅有旧原因标记")
    private Boolean legacyOnly;

    /**
     * 当前用户可见的分管人员。
     */
    @ApiModelProperty("分管人员集合")
    private List<CrmFollowupOwnerRespVo> owners;
}
