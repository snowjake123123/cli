package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 线索联系记录及原始发布人员。
 *
 * @author rex
 * @since 2025-03-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("线索联系记录表 Entity")
@TableName("bo_clue_contact_records")
public class BoClueContactRecords extends BaseModel {

    /**
     * 主键信息id
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "id", value = "主键信息id")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    private Long clueId;

    /**
     * 主题(客户联系记录显示用)
     */
    @ApiModelProperty(name = "theme", value = "主题")
    private String theme;
    /**
     * 回复节点id
     */
    @ApiModelProperty(name = "parentId", value = "回复节点id")
    private Long parentId;

    /**
     * 节点ids(例如id1/id2/id3)
     */
    @ApiModelProperty(name = "parents", value = "节点ids(例如id1/id2/id3)")
    private String parents;

    /**
     * 发布回复内容
     */
    @ApiModelProperty(name = "releaseReplyContent", value = "发布回复内容")
    private String releaseReplyContent;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag = false;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;
}
