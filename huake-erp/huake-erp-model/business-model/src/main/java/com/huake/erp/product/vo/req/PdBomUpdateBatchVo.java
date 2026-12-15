package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.UpdateBatchReqVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Range;

import java.io.Serializable;
import java.util.List;

/**
 * 批量修改
 *
 * @author heyangyang
 * @since 2025-07-02
 */

@Getter
@Setter
public class PdBomUpdateBatchVo extends UpdateBatchReqVo implements Serializable {

    @ApiModelProperty(value = "BOM清单分页查询参数")
    private PdBomPageReqVo reqVo;

    @ApiModelProperty(value = "分类id集合")
    private List<Long> categoryIdList;

    @ApiModelProperty(value = "BOM分级 0 成品 1 半成品 2 物料")
    @Range(min = 0, max = 2, message = "{Range.PdBomUpdateBatchVo.bomGrade}")
    private Integer bomGrade;

    @ApiModelProperty(value = "0 启用 1 禁用")
    @Range(min = 0, max = 1, message = "{Range.PdBomUpdateBatchVo.bomStatus}")
    private Integer bomStatus;
}
