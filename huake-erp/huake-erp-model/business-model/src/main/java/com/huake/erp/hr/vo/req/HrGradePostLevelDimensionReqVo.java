package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 查询岗位职级标准维度请求VO
 *
 * @author lwk
 * @since 2026-07-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradePostLevelDimensionReqVo", description = "查询岗位职级标准维度请求")
public class HrGradePostLevelDimensionReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("岗位ID（可选，为null时不查询岗位标准维度）")
    private Long postId;

    @ApiModelProperty("职级ID（必填）")
    private Long levelId;
}
