package com.huake.erp.co.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 文档分页参数
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoDocumentCategoryPageReqVo", description = "文档分类请求对象")
public class CoDocumentCategoryPageReqVo extends PageVO implements Serializable {

    /**
     * 上级分类id
     */
    @ApiModelProperty(value = "上级分类id")
    private Long categoryId;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 是否是初始化数据(true-是，false-不是)
     */
    private Boolean init;

    /**
     * 创建人id
     */
    private Long createBy;

}
