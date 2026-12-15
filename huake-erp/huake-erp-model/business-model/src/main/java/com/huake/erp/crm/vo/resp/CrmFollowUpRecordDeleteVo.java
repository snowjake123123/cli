package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 跟进记录删除对象
 *
 * @author heyangyang
 * @since 2023-04-14
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CrmFollowUpRecordDeleteVo", description = "CrmFollowUpRecordDeleteVo")
public class CrmFollowUpRecordDeleteVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @NotNull(message = "{NotNull.CrmFollowUpRecordDeleteVo.customerId}")
    private Long customerId;

    /**
     * 删除类型 0 删除 1 彻底删除
     */
    @ApiModelProperty(value = "删除类型 0 删除 1 彻底删除", required = true)
    @NotNull(message = "{NotNull.CrmFollowUpRecordDeleteVo.deleteType}")
    private Integer deleteType;

    /**
     * 要删除的跟进记录
     */
    @NotNull(message = "{NotNull.CrmFollowUpRecordDeleteVo.records}")
    @Valid
    @ApiModelProperty(value = "要删除的数据", required = true)
    private List<CrmFollowUpRecordDeleteRecordTypeVo> records;

}
