package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 文档、分类权限查询入参
 *
 * @author kimi
 * @since 2023-12-15
 **/
@Getter
@Setter
@ApiModel("文档、分类权限查询入参")
@NoArgsConstructor
@AllArgsConstructor
public class DocCategoryAuthSelVo {
    @ApiModelProperty("授权主体ids，可传父节点id")
    private List<Long> objIds;

    @ApiModelProperty("授权主体 0产品分类1公共文档分类2公共文档3产品手册")
    private Integer objType;
}
