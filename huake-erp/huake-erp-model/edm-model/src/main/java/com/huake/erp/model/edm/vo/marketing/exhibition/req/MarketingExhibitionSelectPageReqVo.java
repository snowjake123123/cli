package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 展会下拉分页入参。
 *
 * @author 杨海生
 * @since 2026-07-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("展会下拉分页入参")
public class MarketingExhibitionSelectPageReqVo extends PageVO {
}
