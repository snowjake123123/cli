package com.huake.erp.business.vo.req.sale;

import com.huake.erp.model.base.constants.CommonConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 销售订单版本对比请求实体类（出口/内销通用）
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ApiModel("销售订单版本对比请求实体类")
public class BizSaleOrderVersionCompareReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("变更单ID")
    private Long id;

    @NotNull(message = "基准版本ID不能为空")
    @ApiModelProperty("基准版本ID（version_id）")
    private Long versionBase;

    @NotNull(message = "目标版本ID不能为空")
    @ApiModelProperty("目标版本ID（version_id）")
    private Long versionTarget;

    @ApiModelProperty("基准版本产品页数")
    private Integer pageNumBase = CommonConstants.DEFAULT_PAGE_NUM;

    @ApiModelProperty("基准版本产品每页显示条数")
    private Integer pageSizeBase = CommonConstants.DEFAULT_PAGE_SIZE;

    @ApiModelProperty("目标版本产品页数")
    private Integer pageNumTarget = CommonConstants.DEFAULT_PAGE_NUM;

    @ApiModelProperty("目标版本产品每页显示条数")
    private Integer pageSizeTarget = CommonConstants.DEFAULT_PAGE_SIZE;
}
