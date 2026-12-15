package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 基础资料筛选条件
 *
 * @author kimi
 * @since 2022-12-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysPortBaseDataReqVo", description = "港口分页筛选入参")
public class SysPortBaseDataReqVo extends PageVO {

    /**
     * 基础资料类型
     */
    @ApiModelProperty("基础资料类型")
    private String baseDataType = "Port";

    private Long tenantId;

    @ApiModelProperty("国家id")
    private Long countryId;

    @ApiModelProperty("查询范围： 0 国内， 1国外")
    private Integer radius;

    @ApiModelProperty("应用单据")
    private Integer useBill;
}

