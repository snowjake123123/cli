package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpSupplierIndustry;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 供货商主营行业扩展信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商主营行业扩展信息实体类")
public class BpSupplierIndustryRespVo extends BpSupplierIndustry {

    /**
     * 主营行业名称
     */
    @ApiModelProperty("主营行业名称")
    private String industryName;


}
