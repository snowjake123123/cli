package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 展会维护弹窗届次入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("展会维护弹窗届次入参")
public class MarketingExhibitionMaintainSessionReqVo extends MarketingExhibitionSessionSaveReqVo {
}
