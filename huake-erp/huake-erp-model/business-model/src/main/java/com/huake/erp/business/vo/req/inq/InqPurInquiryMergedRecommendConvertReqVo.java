package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * 将单选合并普通卡迁入已有空推荐子卡。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "单选合并产品转推荐")
public class InqPurInquiryMergedRecommendConvertReqVo {

    /**
     * 当前正式采购单。
     */
    @ApiModelProperty(value = "当前正式采购单")
    @NotNull
    @Positive
    private Long inquiryId;

    /**
     * 推荐产品接口已创建的空推荐子卡ID，后端由该子卡确定母卡，不再创建子卡。
     */
    @ApiModelProperty(value = "已创建的空推荐子卡ID，不是母卡ID或产品档案ID")
    @NotNull
    @Positive
    private Long recommendProductId;

    /**
     * 待转推荐的普通卡。
     */
    @ApiModelProperty(value = "待转推荐的普通卡")
    @NotNull
    @Positive
    private Long sourceProductId;

}
