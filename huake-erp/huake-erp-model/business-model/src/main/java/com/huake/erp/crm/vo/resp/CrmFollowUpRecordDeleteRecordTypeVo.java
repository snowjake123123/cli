package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;

/**
 * 跟进记录删除对象
 *
 * @author heyangyang
 * @since 2023-04-14
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CrmFollowUpRecordDeleteRecordTypeVo", description = "CrmFollowUpRecordDeleteRecordTypeVo")
public class CrmFollowUpRecordDeleteRecordTypeVo {

    /**
     * 删除记录类型有误时使用的国际化资源键。
     */
    public static final String INVALID_RECORD_TYPE_KEY = "Range.CrmFollowUpRecordDeleteRecordTypeVo.recordType";

    /**
     * 记录类型。1：邮件记录，2：客户联系记录，3：指导建议，4：线索联系记录。
     */
    @ApiModelProperty("记录类型。1：邮件记录，2：客户联系记录，3：指导建议，4：线索联系记录（仅 Web 删除）")
    @Range(min = 1, max = 4, message = "{" + INVALID_RECORD_TYPE_KEY + "}")
    private Integer recordType;

    /**
     * 主键id
     */
    @NotNull(message = "{NotNull.CrmFollowUpRecordDeleteRecordTypeVo.id}")
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 邮件分发类型
     */
    @ApiModelProperty("邮件分发类型;0：原始邮件，1：线索邮件，3：分发邮件")
    private Integer dispenseType;

}
