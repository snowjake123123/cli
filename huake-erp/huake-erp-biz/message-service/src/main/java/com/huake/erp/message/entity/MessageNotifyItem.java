package com.huake.erp.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 消息通知配置项（平台级，无租户字段）
 *
 * @author kian
 * @since 2026-10-27
 */
@Getter
@Setter
@ToString
@TableName(value = "message_notify_item")
@ApiModel(value = "MessageNotifyItem", description = "消息通知配置项")
public class MessageNotifyItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 4127893305813650129L;

    @TableId(type = IdType.INPUT)
    @ApiModelProperty("配置项编码")
    private String itemCode;

    @ApiModelProperty("一级模块编码")
    private String groupCode;

    @ApiModelProperty("一级模块名称（中文）")
    private String groupName;

    @ApiModelProperty("一级模块名称（英文）")
    private String groupNameEn;

    @ApiModelProperty("模块内小节（中文，可空）")
    private String sectionName;

    @ApiModelProperty("模块内小节（英文，可空）")
    private String sectionNameEn;

    @ApiModelProperty("配置项名称（中文）")
    private String itemName;

    @ApiModelProperty("配置项名称（英文）")
    private String itemNameEn;

    @ApiModelProperty("说明：什么时候提醒（中文）")
    private String itemDesc;

    @ApiModelProperty("说明：什么时候提醒（英文）")
    private String itemDescEn;

    /**
     * 逗号分隔，满足其一即显示；空表示不限。用户菜单已按租户版本（含单独开通）与角色计算
     */
    @ApiModelProperty("显示所需菜单权限")
    private String menuPerms;
    /**
     * 逗号分隔的一级模块（顶级菜单 ID），用户拥有其中任一模块下的菜单才显示；空表示不限。版本或角色没有该模块时整组不显示
     */
    @ApiModelProperty("显示所需一级模块")
    private String moduleMenuIds;
    /**
     * 菜单权限之外的显示条件，见 NotifyVisibleRuleEnum；空表示不限
     */
    @ApiModelProperty("显示附加条件")
    private String visibleRule;

    @ApiModelProperty("是否必选")
    private Boolean isRequired;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("删除标志 0未删除 1已删除")
    private Integer deleteFlag;

    private Date createTime;

    private Date updateTime;
}
