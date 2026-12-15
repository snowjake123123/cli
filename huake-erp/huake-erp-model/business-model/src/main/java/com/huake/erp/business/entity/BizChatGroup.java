package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.resp.BizChatMemberVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 销售询价单聊天组群表(BizChatGroup)实体类
 *
 * @author sunxk
 * @since 2023-03-25
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "biz_chat_group")
@ApiModel(value = "BizChatGroup", description = "销售询价单聊天组群表")
public class BizChatGroup extends BaseModel {

    @Serial
    private static final long serialVersionUID = -15147847947822106L;


    @ApiModelProperty("主键")
    @TableId
    private Long groupId;

    @ApiModelProperty("单据ID")
    @NotNull(message = "{NotNull.BizChatGroup.billId}")
    private Long billId;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("单据类型 1销售询价单 5采购询价单")
    private Integer billType;

    @ApiModelProperty("客户ID")
    @NotNull(message = "{NotNull.BizChatGroup.customerId}")
    private Long customerId;

    @ApiModelProperty("原始客户ID")
    private Long originalCustomerId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;

    @TableField(exist = false)
    @ApiModelProperty("群组成员")
    private List<BizChatMemberVo> members;

}
