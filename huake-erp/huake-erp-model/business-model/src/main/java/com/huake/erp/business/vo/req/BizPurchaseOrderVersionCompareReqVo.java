package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.constants.CommonConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单版本对比请求实体类
 *
 * @author 杨海生
 * @since 2026-02-27
 */
@Getter
@Setter
@ApiModel("采购订单版本对比请求实体类")
public class BizPurchaseOrderVersionCompareReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

//    @NotNull(message = "{NotNull.BizPurchaseOrderVersionCompareReqVo.id}")
    @ApiModelProperty("变更单ID")
    private Long id;

    @NotNull(message = "{NotNull.BizPurchaseOrderVersionCompareReqVo.versionBase}")
    @ApiModelProperty("基准版本ID（version_id）")
    private Long versionBase;

    @NotNull(message = "{NotNull.BizPurchaseOrderVersionCompareReqVo.versionTarget}")
    @ApiModelProperty("目标版本ID（version_id）")
    private Long versionTarget;

    /**
     * 当前页
     */
    @ApiModelProperty("页数")
    private Integer pageNumBase = CommonConstants.DEFAULT_PAGE_NUM;

    /**
     * 条数
     */
    @ApiModelProperty("每页显示条数")
    private Integer pageSizeBase = CommonConstants.DEFAULT_PAGE_SIZE;

    /**
     * 当前页
     */
    @ApiModelProperty("页数")
    private Integer pageNumTarget = CommonConstants.DEFAULT_PAGE_NUM;

    /**
     * 条数
     */
    @ApiModelProperty("每页显示条数")
    private Integer pageSizeTarget = CommonConstants.DEFAULT_PAGE_SIZE;
}
