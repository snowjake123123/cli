package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 移动端拜访记录保存入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("移动端拜访记录保存入参")
public class MarketingExhibitionAppVisitSaveReqVo extends MarketingExhibitionVisitSaveReqVo {
}
