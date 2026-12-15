package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 拜访记录删除入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("拜访记录删除入参")
public class MarketingExhibitionVisitDeleteReqVo extends PermissionParamVo {

    @ApiModelProperty("拜访记录ID")
    private Long id;

    @ApiModelProperty("拜访记录ID集合（批量删除时传入，优先于 id）")
    private List<Long> ids;
}
