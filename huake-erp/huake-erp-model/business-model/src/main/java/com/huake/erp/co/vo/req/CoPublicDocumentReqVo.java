package com.huake.erp.co.vo.req;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

/**
 * 公共文档表(CoPublicDocument)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPublicDocumentReqVo")
public class CoPublicDocumentReqVo extends PageVO {
    private static final long serialVersionUID = 296193539798269936L;
    /**
     * 分类id
     */
    @ApiModelProperty(value = "分类id")
    private Long categoryId = NumberConstants.LONG_ZERO;
    /**
     * 是否当前分类
     */
    @ApiModelProperty(value = "是否当前分类 true 是 false 否")
    private Boolean currentCategory;

    /**
     * 创建时间开始
     */
    @ApiModelProperty(value = "创建时间开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createDateBegin;

    /**
     * 创建时间结束
     */
    @ApiModelProperty(value = "创建时间结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createDateEnd;

    /**
     * 文档类型 0 正常文档 1 回收站文档
     */
    @ApiModelProperty(value = "文档类型 0 正常文档 1 回收站文档")
    @NotNull(message = "{NotNull.CoPublicDocumentReqVo.documentType}")
    private Integer documentType;

    /**
     * 排序方式 asc 升序 desc 降序
     */
    @ApiModelProperty(value = "排序方式 asc 升序 desc 降序")
    private String createDateSort;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 分类id集合
     */
    @ApiModelProperty(value = "分类id集合", hidden = true)
    private List<Long> categoryIds;
    /**
     * 文档id集合
     */
    @ApiModelProperty(value = "文档id集合", hidden = true)
    private List<Long> docIds;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    private List<Long> createIds;

}

