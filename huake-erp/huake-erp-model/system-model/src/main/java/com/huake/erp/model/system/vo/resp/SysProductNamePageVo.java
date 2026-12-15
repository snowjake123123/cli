package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品名称(SysProductNamePageVo)详情类
 *
 * @author kimi
 * @since 2022-12-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysProductNamePageVo", description = "产品名称-详情类")
public class SysProductNamePageVo extends BaseVo {
    /**
     * 产品名称id
     */
    @ApiModelProperty("产品名称id，更新必填")
    private Long productNameId;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String productName;
    /**
     * 所属组织
     */
    @ApiModelProperty("所属组织")
    private Long orgId;
    /**
     * 所属组织名称
     */
    @ApiModelProperty("所属组织名称")
    private String orgName;
    /**
     * 启用禁用标志 0启用1禁用
     */
    @ApiModelProperty("启用禁用标志 0启用1禁用")
    private Integer status;

}

