package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 跟进记录删除
 *
 * @author heyangyang
 * @since 2025-03-01
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowUpRecordModuleDelReqVo", description = "CrmFollowUpRecordModuleDelReqVo")
public class CrmFollowUpRecordModuleDelReqVo implements Serializable {

    /**
     * 记录类型；1：邮件记录，2：联系记录 3: 指导建议
     */
    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录")
    @Range(min = 1, max = 3, message = "{Range.CrmFollowUpRecordModuleDelReqVo.recordType}")
    private Integer recordType;

    /**
     * 主键id
     */
    @NotNull(message = "{NotNull.CrmFollowUpRecordModuleDelReqVo.id}")
    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("邮件分发类型;0：原始邮件，1：线索邮件，3：分发邮件")
    private Integer dispenseType;

}
