package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会纠错提交入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会纠错提交入参")
public class MarketingExhibitionCorrectionSubmitReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5405765943346845119L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("错误类型集合")
    private List<Integer> errorTypes;

    @ApiModelProperty("错误说明")
    private String errorDescription;
}
