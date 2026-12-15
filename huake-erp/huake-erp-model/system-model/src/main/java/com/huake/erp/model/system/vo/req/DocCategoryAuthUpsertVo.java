package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 分类授权入参
 *
 * @author kimi
 * @since 2023-11-20
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "DocCategoryAuthUpsertVo", description = "分类授权入参")
public class DocCategoryAuthUpsertVo {
    @ApiModelProperty("分类id")
    private List<Long> objIds;

    @ApiModelProperty("用户id")
    private List<Long> userIds;

    @ApiModelProperty("部门id")
    private List<Long> deptIds;

    @ApiModelProperty("分类类别 0产品分类1公共文档分类")
    @NotNull(message = "{NotNull.DocCategoryAuthUpsertVo.objType}")
    private Integer objType;

}
