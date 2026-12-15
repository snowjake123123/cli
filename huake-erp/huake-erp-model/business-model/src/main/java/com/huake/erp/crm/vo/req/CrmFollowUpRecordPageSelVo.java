package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 跟进记录分页数据查询
 *
 * @author heyangyang
 * @since 2023-04-13
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmFollowUpRecordPageSelVo", description = "CrmFollowUpRecordPageSelVo")
public class CrmFollowUpRecordPageSelVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5571451086570278464L;

    /**
     * 记录类型；0:查询全部 1：邮件记录，2：联系记录 3: 指导建议 4: 线索跟进记录
     */
    @ApiModelProperty(value = "记录类型；0:查询全部 1：邮件记录，2：联系记录 3: 指导建议 4: 线索跟进记录 5: 沟通记录", required = true)
    @Range(min = 0, max = 6, message = "{Range.CrmFollowUpRecordPageSelVo.recordType}")
    @NotNull(message = "{NotNull.CrmFollowUpRecordPageSelVo.recordType}")
    private Integer recordType;

    /**
     * 联系方向;1:进，2:出
     */
    @ApiModelProperty(value = "联系方向;1:进，2:出")
    @Range(min = 1, max = 2, message = "{Range.CrmFollowUpRecordPageSelVo.isInto}")
    private Integer isInto;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id", required = true)
    @NotNull(message = "{NotNull.CrmFollowUpRecordPageSelVo.customerId}")
    private Long customerId;

    /**
     * 客户类型BizSourceBillTypeEnum
     */
    @ApiModelProperty(value = "客户类型BizSourceBillTypeEnum", hidden = true)
    private Integer sourceBillType;

    /**
     * 联系id
     */
    @ApiModelProperty("联系id")
    private Long contactId;

    /**
     * 分管人用户id
     */
    @ApiModelProperty("分管人用户id")
    private Long userId;

    /**
     * 邮件备注状态；1:未备注，2:已备注
     */
    @ApiModelProperty("邮件备注状态；1:未备注，2:已备注")
    private Integer remarksStatus;

    /**
     * 邮件备注内容，模糊查询
     */
    @ApiModelProperty("邮件备注内容，模糊查询")
    @Size(max = 20, message = "{Size.CrmFollowUpRecordPageSelVo.remarksContent}")
    private String remarksContent;

    /**
     * 当前用户id
     */
    @ApiModelProperty("当前用户id")
    private Long currentUserId;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    /**
     * 查询邮件记录的条件 有查询邮件 没有 不查询邮件
     */
    @ApiModelProperty(value = "查询邮件记录的条件", hidden = true)
    private CrmFollowUpRecordMailVo mail;

    /**
     * 查询邮件记录的条件 有：查询联系记录 没有：不查询联系记录
     */
    @ApiModelProperty(value = "联系记录查询", hidden = true)
    private CrmContactRecord contactRecord;

    /**
     * 指导建议 有：查询指导建议 没有：不查询指导建议
     */
    @ApiModelProperty(value = "指导建议", hidden = true)
    private CrmGuidingSuggestionReqVo suggestion;

    /**
     * 归并邮件
     */
    @ApiModelProperty(value = "归并邮件", hidden = true)
    private Boolean mergeMail;

    /**
     * 客户线索联系记录
     */
    @ApiModelProperty(value = "客户线索联系记录", hidden = true)
    private CrmClueContactRecordReqVo clueContactRecord;

    /**
     * 客户沟通记录
     */
    @ApiModelProperty(value = "客户沟通记录", hidden = true)
    private CrmChatRecordReqVo chatRecord;
}
