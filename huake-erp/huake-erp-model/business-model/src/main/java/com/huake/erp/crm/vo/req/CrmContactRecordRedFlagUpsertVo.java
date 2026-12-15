package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 新增/编辑客户联系记录
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Getter
@Setter
@ApiModel(value = "CrmContactRecordRedFlagUpsertVo")
public class CrmContactRecordRedFlagUpsertVo implements Serializable {

    @ApiModelProperty
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CrmContactRecord.recordId}")
    private Long recordId;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag;

}
