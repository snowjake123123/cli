package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 批量调整
 *
 * @author heyangyang
 * @since 2025-07-02
 */

@Getter
@Setter
public class UpdateBatchReqVo implements Serializable {

    /**
     * 主键id集合
     */
    @ApiModelProperty(value = "单据id")
    private List<Long> orderIds;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

}
