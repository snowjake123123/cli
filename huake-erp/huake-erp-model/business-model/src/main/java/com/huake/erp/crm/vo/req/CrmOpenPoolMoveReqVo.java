package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmOpenPoolMoveReqVo", description = "公海池移动操作入参")
public class CrmOpenPoolMoveReqVo {

    @NotNull(message = "{NotNull.CrmOpenPoolMoveReqVo.ids}")
    @ApiModelProperty("客户id列表")
    @CustomerId
    private List<Long> ids;

    @NotNull(message = "{NotNull.CrmOpenPoolMoveReqVo.target}")
    @ApiModelProperty("迁移目标 客户池：2，黑名单：3")
    private Integer target;

    @ApiModelProperty("原因")
    @Reason
    private String reason;
}
