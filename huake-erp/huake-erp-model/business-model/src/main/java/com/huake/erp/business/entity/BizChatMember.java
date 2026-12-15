package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 聊天组群成员表(BizChatMember)实体类
 *
 * @author sunxk
 * @since 2023-03-25
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "biz_chat_member")
@ApiModel(value = "BizChatMember", description = "聊天组群成员表")
public class BizChatMember extends BaseModel {

    @Serial
    private static final long serialVersionUID = -65456762314657497L;


    @ApiModelProperty("成员id")
    @TableId
    private Long memberId;

    @ApiModelProperty("用户Id")
    private Long userId;

    @ApiModelProperty("是否移除用户")
    private Boolean isRemove;

    @ApiModelProperty("组群Id")
    private Long groupId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField(exist = false)
    private Long createBy;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;


}

