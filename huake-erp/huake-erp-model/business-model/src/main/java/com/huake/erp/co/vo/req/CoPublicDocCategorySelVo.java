package com.huake.erp.co.vo.req;


import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Collection;
import java.util.List;

/**
 * 公共文档分类表(CoPublicDocCategory)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPublicDocCategorySelVo", description = "公共文档分类表-实体类")
public class CoPublicDocCategorySelVo extends PageVO {
    private static final long serialVersionUID = 401150713236129425L;
    /**
     * 上级分类id
     */
    @ApiModelProperty("上级分类id")
    private Long parentId = NumberConstants.LONG_ZERO;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty("创建人漏斗")
    private List<Long> createIds;

    @ApiModelProperty(value = "分类id集合", hidden = true)
    private Collection<Long> categoryIds;


}

