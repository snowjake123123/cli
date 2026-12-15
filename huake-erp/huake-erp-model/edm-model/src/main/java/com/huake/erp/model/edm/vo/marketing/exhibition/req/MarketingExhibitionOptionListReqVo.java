package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 展会公共选项分页入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("展会公共选项分页入参")
public class MarketingExhibitionOptionListReqVo extends PageVO {

    @ApiModelProperty("选项类型：1展会类别 2频次 3期数")
    private Integer optionType;
}
