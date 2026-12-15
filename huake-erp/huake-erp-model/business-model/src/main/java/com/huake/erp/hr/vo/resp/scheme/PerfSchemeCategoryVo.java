package com.huake.erp.hr.vo.resp.scheme;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-30
 */
@Getter
@Setter
@ToString
@ApiModel("考核方案左侧分类响应实体类")
public class PerfSchemeCategoryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3085673984865694191L;

    @ApiModelProperty("全部数量")
    private Long total;

    @ApiModelProperty("部门分类及数量")
    private List<PerfSchemeCategoryRespVo> respVo;

}
