package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.bo.entity.BoClueContactRecords;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: 线索联系记录表 Vo
 * @Date: 2025-03-05
 */
@ApiModel("线索联系记录表 Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueContactRecordsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1980925013976751280L;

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
    private Long clueId;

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
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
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
     * 创建人姓名
     */
    @ApiModelProperty(name = "createName", value = "创建人姓名")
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
     * 头像的路径
     */
    @ApiModelProperty("头像的路径")
    private String userAvatar;

    /**
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoClueContactRecordsVo fromEntity(BoClueContactRecords entity) {
        BoClueContactRecordsVo vo = new BoClueContactRecordsVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }
}
