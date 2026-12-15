package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单一待跟进原因及可确认的记录数量。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowupReasonSummaryRespVo", description = "单一待跟进原因摘要")
public class CrmFollowupReasonSummaryRespVo implements Serializable {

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
     * 仅新来源记录类原因返回确认数量。
     */
    @ApiModelProperty("当前有效来源记录数")
    private Long recordCount;

    /**
     * true 表示仅能确认旧原因标记，不能定位来源记录。
     */
    @ApiModelProperty("是否仅有旧原因标记")
    private Boolean legacyOnly;

}
