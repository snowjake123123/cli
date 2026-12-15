package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsInvoicingApplication;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 开票申请 新增/修改
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@ApiModel(value = "FmsInvoicingApplicationUpsertVo")
public class FmsInvoicingApplicationUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4640032946679114928L;

    /**
     * 开票基础信息
     */
    @ApiModelProperty(value = "开票基础信息")
    @Valid
    @NotNull(message = "{NotNull.FmsInvoicingApplicationUpsertVo.application}")
    private FmsInvoicingApplication application;

    @ApiModelProperty(value = "源单卡片列表，支持多卡片同时提交", required = true)
    @NotNull(message = "{NotNull.FmsInvoicingApplicationUpsertVo.sourceCardList}")
    @Size(min = 1, message = "{Size.FmsInvoicingApplicationUpsertVo.sourceCardList}")
    @Valid
    private List<FmsInvoiceApplicationSourceCardDTO> sourceCardList;

}
