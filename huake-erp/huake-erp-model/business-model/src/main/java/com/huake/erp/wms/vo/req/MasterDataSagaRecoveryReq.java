package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 原主数据Saga受控恢复请求，冻结内容与当前档案全部由服务端读取。
 *
 * @author kimi0614
 * @since 2026-10-21
 */
@Getter
@Setter
@ApiModel("原主数据Saga恢复请求")
public class MasterDataSagaRecoveryReq {

    /**
     * 原主数据Saga实例ID。
     */
    @NotNull
    @ApiModelProperty(value = "原主数据Saga实例ID", required = true)
    private Long sagaId;
}
