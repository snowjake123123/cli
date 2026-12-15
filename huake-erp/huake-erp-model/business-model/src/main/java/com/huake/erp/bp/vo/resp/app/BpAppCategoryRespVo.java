package com.huake.erp.bp.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * app端邮件选择业务伙伴分类数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("app端邮件选择业务伙伴分类数据响应实体类")
public class BpAppCategoryRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2301891975684757680L;

    @ApiModelProperty("主键id")
    private Long categoryId;

    @ApiModelProperty("分类名称")
    private String categoryName;

    @ApiModelProperty("父节点id")
    private Long parentId;

    @ApiModelProperty("子节点集合")
    private List<BpAppCategoryRespVo> children;

    @ApiModelProperty("子节点个数")
    private Integer childNum;

    @ApiModelProperty("是否是初始化数据")
    private Boolean initData;

}
