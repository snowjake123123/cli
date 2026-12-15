package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 主营行业修改请求参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-05
 */
@Getter
@Setter
@ToString
@ApiModel("主营行业修改请求参数")
public class MainIndustryEditReqVo implements Serializable {

    @ApiModelProperty("主营行业新增修改参数对象")
    private MainIndustryAddVo mainIndustryAddVo;

    @ApiModelProperty("主营行业修改数据字段")
    private MainIndustryEditDataVo mainIndustryEditDataVo;

}
