package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 产品库存预警统计请求VO
 *
 * @author lwk
 * @since 2026-01-19 16:07:01
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsInvWarningStatisticalReq对象", description = "产品库存预警统计请求VO")
public class WmsInvWarningStatisticalReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 7521507767799627560L;

    @ApiModelProperty("产品名称（模糊查询）")
    private String pdCnName;

    @ApiModelProperty("规则名称（模糊查询）")
    private String ruleName;

    @ApiModelProperty("仓库名称（模糊查询）")
    private String warehouseName;

    @ApiModelProperty("预警级别漏斗")
    private List<Integer> warningLevelList;

    @ApiModelProperty("规则id")
    private Long ruleId;

    @ApiModelProperty(value = "是否启用", hidden = true)
    private Boolean enabled;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
