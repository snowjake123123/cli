package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 手机端-库存余额产品分页查询入参。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额产品分页查询入参")
public class WmsMobileInvListReqVo extends PageVO {

    /**
     * 关键词，匹配产品编码/中英文名/中文型号/中文规格/SKU编码
     */
    @ApiModelProperty(value = "关键词，匹配产品编码/中英文名/中文型号/中文规格/SKU编码")
    private String keyword;
}
