package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 出口订单制单人查询
 *
 * @author heyangyang
 * @since 2025-06-10
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizExportOrderCreatorVo extends KeywordVo implements Serializable {

    @ApiModelProperty(value = "状态 1：未完成、执行中  3 已完成 已关闭")
    private Integer tab;

}
