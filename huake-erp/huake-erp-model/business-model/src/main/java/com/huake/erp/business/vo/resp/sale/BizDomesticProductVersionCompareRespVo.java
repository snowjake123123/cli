package com.huake.erp.business.vo.resp.sale;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 内销订单版本对比-产品分页响应实体类
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ApiModel("内销订单版本对比-产品分页响应实体类")
public class BizDomesticProductVersionCompareRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基准版本产品分页列表")
    private Page<BizDomesticOrderProductDetailRespVo> baseProducts;

    @ApiModelProperty("目标版本产品分页列表")
    private Page<BizDomesticOrderProductDetailRespVo> targetProducts;

    @ApiModelProperty("基准版本产品差异字段Map，key为产品ID，value为差异字段Map")
    private Map<Long, Map<String, Boolean>> baseDiffFields;

    @ApiModelProperty("目标版本产品差异字段Map，key为产品ID，value为差异字段Map")
    private Map<Long, Map<String, Boolean>> targetDiffFields;
}
