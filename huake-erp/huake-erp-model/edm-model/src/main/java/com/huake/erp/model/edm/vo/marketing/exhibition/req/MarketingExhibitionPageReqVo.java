package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 展会目录分页入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("展会目录分页入参")
public class MarketingExhibitionPageReqVo extends PageVO {

    @ApiModelProperty(value = "当前租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty(value = "当前用户ID", hidden = true)
    private Long userId;

    @ApiModelProperty(value = "排序SQL", hidden = true)
    private String sortSql;

    @ApiModelProperty("展会类别选项ID集合")
    private List<Long> categoryOptionIds;

    @ApiModelProperty("频次选项ID集合")
    private List<Long> frequencyOptionIds;

    @ApiModelProperty("展会状态集合")
    private List<Integer> exhibitionStatuses;

    @ApiModelProperty("星标筛选")
    private Boolean favoriteFlag;
}
