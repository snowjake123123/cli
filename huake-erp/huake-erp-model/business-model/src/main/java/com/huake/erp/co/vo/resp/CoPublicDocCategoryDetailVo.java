package com.huake.erp.co.vo.resp;


import com.huake.erp.co.entity.CoPublicDocCategory;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 公共文档分类表(CoPublicDocCategory)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPublicDocCategoryDetailVo", description = "公共文档分类表-实体类")
public class CoPublicDocCategoryDetailVo implements Serializable {
    private static final long serialVersionUID = 401150713236129425L;

    @ApiModelProperty("分类信息")
    private CoPublicDocCategory category;

    @ApiModelProperty("授权信息")
    private DocCategoryAuthRespVo authResp;
}

