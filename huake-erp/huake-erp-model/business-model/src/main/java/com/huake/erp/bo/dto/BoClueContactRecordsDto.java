package com.huake.erp.bo.dto;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoClueContactRecords;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: 线索联系记录表 Dto
 * @Date: 2025-03-05
 */
@ApiModel("线索联系记录表 Dto")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueContactRecordsDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -9099031932616891150L;

    /**
     * 主键信息id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键信息id")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    @NotNull(message = "{NotNull.BoClueContactRecordsDto.clueId}")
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

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty(name = "updateTime", value = "更新时间")
    private Date updateTime;

    /**
     * 创建人
     */
    @ApiModelProperty(name = "createBy", value = "创建人")
    private Long createBy;

    /**
     * 创建人名称
     */
    @ApiModelProperty(name = "createName", value = "创建人名称")
    private String createName;

    /**
     * 更新人
     */
    @ApiModelProperty(name = "updateBy", value = "更新人")
    private Long updateBy;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

    /**
     * dto 转 entity
     *
     * @return entity
     */
    public BoClueContactRecords toEntity() {
        BoClueContactRecords entity = new BoClueContactRecords();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }
}
