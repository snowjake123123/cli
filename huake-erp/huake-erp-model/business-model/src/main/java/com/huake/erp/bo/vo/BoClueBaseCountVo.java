package com.huake.erp.bo.vo;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 商机线索base数量返回Vo
 *
 * @author rex
 * @date 2025/03/11
 */
@ApiModel("商机线索base数量返回Vo")
@Setter
@Getter
@ToString(callSuper = true)
public class BoClueBaseCountVo {

    /**
     * 全部数量
     */
    @ApiModelProperty("全部数量")
    private Long allCount = NumberConstants.LONG_ZERO;

    /**
     * 未跟进数量
     */
    @ApiModelProperty("未跟进数量")
    private Long notFollowUpCount = NumberConstants.LONG_ZERO;

    /**
     * 跟进中数量
     */
    @ApiModelProperty("跟进中数量")
    private Long followUpCount = NumberConstants.LONG_ZERO;

    /**
     * 已关闭数量
     */
    @ApiModelProperty("已关闭数量")
    private Long closedCount = NumberConstants.LONG_ZERO;
}
