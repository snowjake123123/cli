package com.huake.erp.co.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.util.List;

/**
 * 公共文档表(CoPublicDocument)实体类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "co_public_document")
@ApiModel(value = "CoPublicDocument", description = "公共文档表-实体类")
public class CoPublicDocument extends BaseModel {

    @Serial
    private static final long serialVersionUID = 296193539798269936L;
    /**
     * 文档id
     */
    @ApiModelProperty("文档id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long documentId;
    /**
     * 文档编码
     */
    @ApiModelProperty("文档编码")
    private String code;
    /**
     * 文件名称
     */
    @ApiModelProperty("文件名称")
    private String name;
    /**
     * 文档类型 0 正常文档 1 回收站文档
     */
    @ApiModelProperty("文档类型 0 正常文档 1 回收站文档")
    private Integer documentType;
    /**
     * 文件id
     */
    @ApiModelProperty("文件id")
    @TableField(value = "related_id")
    private Long relatedId;

    /**
     * 文件信息
     */
    @ApiModelProperty("文件信息")
    @TableField(exist = false)
    private List<BizFileReq> fileReq;

    /**
     * 文件详情信息
     */
    @ApiModelProperty("文件详情信息")
    @TableField(exist = false)
    private List<BizFileResp> fileResp;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("用户id")
    @TableField(exist = false)
    private List<Long> userIds;

    @ApiModelProperty("部门id")
    @TableField(exist = false)
    private List<Long> deptIds;

    @ApiModelProperty("分类ids")
    @TableField(exist = false)
    @NotEmpty(message = "{NotEmpty.CoPublicDocument.categoryIds}")
    private List<Long> categoryIds;
}

