package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 分页查询条件
 *
 * @author heyangyang
 * @since 2025-07-02
 */

@Getter
@Setter
public class PdBomOperationRecordPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty(value = "bom主键id")
    @NotNull(message = "{NotNull.PdBomOperationRecordPageReqVo.bomIdList}")
    private List<Long> bomIdList;

}
