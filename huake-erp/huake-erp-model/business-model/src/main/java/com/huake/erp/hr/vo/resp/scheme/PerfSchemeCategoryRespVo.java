package com.huake.erp.hr.vo.resp.scheme;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 考核方案分类响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-18
 */
@Getter
@Setter
@ToString
@ApiModel("考核方案分类响应实体类")
public class PerfSchemeCategoryRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6785200671059007181L;

    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("分类名称")
    private String categoryName;

    @ApiModelProperty("分类下数据数量")
    private Long dataNum;

}
