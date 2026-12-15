package com.huake.erp.crm.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 跟进记录分页返回数据
 *
 * @author heyangyang
 * @since 2023-04-13
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmFollowUpRecordRespVo", description = "CrmFollowUpRecordRespVo")
@NoArgsConstructor
@AllArgsConstructor
public class CrmFollowUpRecordRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3640002082308136761L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("主题")
    private String subject;

    @ApiModelProperty("是否已读")
    private Boolean isSeen = false;

    @ApiModelProperty("是否重要邮件")
    private Boolean redFlag = false;

    @ApiModelProperty("是否包含附件")
    private Boolean hasAttachment;

    @ApiModelProperty(value = "联系方向;1:进，2:出")
    @TableField(value = "is_into")
    private Integer isInto;

    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录 3: 指导建议 4: 线索跟进记录")
    private Integer recordType;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("跟进人(创建人)")
    private String followUpName;

    @ApiModelProperty("联系人名称")
    private String contactName;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("指导建议 接收人")
    private String receiveUserName;

    @ApiModelProperty("是否分发来源的邮件")
    private Boolean isDispense;

    @ApiModelProperty("类型 1-分发")
    private Integer dispenseType;

    @ApiModelProperty("是否被分发 即源邮件分发给别人 对源邮件的状态叫被分发")
    private Boolean isBeDispense;

    @ApiModelProperty("被分发类型 1-分发 2-归并")
    private Integer beDispenseType;

    @ApiModelProperty("邮箱账号")
    private String fromAddress;

    @ApiModelProperty("是否归并 默认否")
    private Boolean isMerger = false;

    @ApiModelProperty("邮件优先级")
    private String priority;

    // 账号类型
    @ApiModelProperty("账号类型")
    private String accountType;

    // 沟通联系人的沟通账号
    @ApiModelProperty("沟通联系人的沟通账号")
    private String chatNumber;

    // 分管人的沟通账号
    @ApiModelProperty("分管人的沟通账号")
    private String number;

    // 沟通账号的分管人名称
    @ApiModelProperty("沟通账号的分管人名称")
    private String chargeUserNames;
}
