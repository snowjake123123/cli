package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 库存预警规则查询请求VO
 *
 * @author system
 * @since 2024-01-20
 */
@Data
@ApiModel(value = "WmsInvWarningRuleQueryReqVo对象", description = "库存预警规则查询请求VO")
public class WmsInvWarningRuleQueryReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则名称（模糊搜索）
     */
    @ApiModelProperty(value = "规则名称（模糊搜索）")
    private String ruleName;

    /**
     * 产品名称（模糊搜索）
     */
    @ApiModelProperty(value = "产品名称（模糊搜索）")
    private String productName;

    /**
     * 仓库名称（模糊搜索）
     */
    @ApiModelProperty(value = "仓库名称（模糊搜索）")
    private String warehouseName;

    /**
     * 预警级别：1-普通，2-警告，3-紧急
     */
    @ApiModelProperty(value = "预警级别：1-普通，2-警告，3-紧急")
    private List<Integer> warningLevel;

    /**
     * 是否启用：0-禁用，1-启用
     */
    @ApiModelProperty(value = "是否启用：0-禁用，1-启用")
    private List<Integer> isEnable;

    /**
     * 排序字段：maxWarningStock（最大预警库存）、minWarningStock（最小预警库存）
     */
    @ApiModelProperty(value = "排序字段：maxWarningStock（最大预警库存）、minWarningStock（最小预警库存）")
    private String orderByField;

    /**
     * 排序方式：asc（升序）、desc（降序）
     */
    @ApiModelProperty(value = "排序方式：asc（升序）、desc（降序）")
    private String orderByType;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
