package com.huake.erp.fms.declaration.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 退税申报批次批量删除请求。
 *
 * <p>仅支持删除到账状态均为未到账的批次，存在不满足条件的批次时整体拒绝；
 * 删除后按出口货物报关单号联动重算电子报关单的申报状态与申报批次归属。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel(value = "DeclarationBatchDeleteReqVo", description = "退税申报批次批量删除请求")
public class DeclarationBatchDeleteReqVo {

    @ApiModelProperty("待删除的申报批次主表 ID 集合")
    @NotEmpty(message = "{NotEmpty.DeclarationBatchDeleteReqVo.batchIds}")
    private List<Long> batchIds;
}
