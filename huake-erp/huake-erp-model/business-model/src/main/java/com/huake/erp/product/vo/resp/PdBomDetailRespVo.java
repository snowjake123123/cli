package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdBom;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * bom详情页数据返回
 *
 * @author heyangyang
 * @since 2025-07-03
 */

@Getter
@Setter
public class PdBomDetailRespVo extends PdBom implements Serializable {

    @ApiModelProperty(value = "创建人")
    private String createName;

}
