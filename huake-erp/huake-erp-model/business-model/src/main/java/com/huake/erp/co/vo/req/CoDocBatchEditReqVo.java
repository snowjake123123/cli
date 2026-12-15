package com.huake.erp.co.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 分类授权
 *
 * @author kimi
 * @since 2023-11-20
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "CoDocBatchEditReqVo", description = "分类授权入参")
public class CoDocBatchEditReqVo {

    @ApiModelProperty("分类ids")
    @NotEmpty(message = "{NotEmpty.CoDocBatchEditReqVo.categoryIds}")
    private List<Long> categoryIds;
    /**
     * 文档id集合
     */
    @ApiModelProperty(value = "文档id集合")
    @NotEmpty(message = "{NotEmpty.CoDocBatchEditReqVo.docIds}")
    private List<Long> docIds;

}
