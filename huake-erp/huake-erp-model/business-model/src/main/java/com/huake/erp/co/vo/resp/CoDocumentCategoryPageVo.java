package com.huake.erp.co.vo.resp;

import com.huake.erp.co.entity.CoDocumentCategory;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 文档分类列表页数据返回
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoDocumentCategoryPageVo", description = "文档分类返回对象")
public class CoDocumentCategoryPageVo extends CoDocumentCategory implements Serializable {

    /**
     * 上级分类名称
     */
    @ApiModelProperty(name = "上级分类名称")
    private String parentName;

    /**
     * 创建人名称
     */
    @ApiModelProperty(name = "创建人名称")
    private String createName;
}
