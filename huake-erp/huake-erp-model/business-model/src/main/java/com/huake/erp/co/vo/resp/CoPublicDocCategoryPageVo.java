package com.huake.erp.co.vo.resp;


import com.huake.erp.co.entity.CoPublicDocCategory;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 公共文档分类表(CoPublicDocCategory)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPublicDocCategoryPageVo", description = "公共文档分类列表响应")
public class CoPublicDocCategoryPageVo extends CoPublicDocCategory {

    @ApiModelProperty("上级分类名称")
    private String parentName;

    @ApiModelProperty("授权用户")
    private String authUserName;

    @ApiModelProperty("授权部门")
    private String authDeptName;
}

