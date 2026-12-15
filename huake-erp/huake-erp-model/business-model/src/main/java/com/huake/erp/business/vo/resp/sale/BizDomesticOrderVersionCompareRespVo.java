package com.huake.erp.business.vo.resp.sale;

import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 内销订单版本对比响应实体类
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ApiModel("内销订单版本对比响应实体类")
public class BizDomesticOrderVersionCompareRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基准版本详情（不含产品信息）")
    private BizDomesticOrderDetailVo baseVersion;

    @ApiModelProperty("目标版本详情（不含产品信息）")
    private BizDomesticOrderDetailVo targetVersion;

    @ApiModelProperty("差异字段Map，结构为 {section: {fieldName: true}} 或 {section: {index: {fieldName: true}}}")
    private Map<String, Object> diffFields;
}
