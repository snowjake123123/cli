package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会纠错提交返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会纠错提交返参")
public class MarketingExhibitionCorrectionSubmitRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2929992998985930984L;

    @ApiModelProperty("纠错记录ID")
    private Long correctionId;

    @ApiModelProperty("纠错状态")
    private Integer correctionStatus;

    @ApiModelProperty("邮件状态")
    private Integer mailStatus;
}
