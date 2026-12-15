package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 拜访记录编辑入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("拜访记录编辑入参")
public class MarketingExhibitionVisitUpdateReqVo extends MarketingExhibitionVisitSaveReqVo {

    @ApiModelProperty("拜访记录ID")
    private Long id;

    @ApiModelProperty("乐观锁版本")
    private Integer version;
}
