package com.huake.erp.bp.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.bp.entity.BpCategory;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 分类信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-16
 */
@Getter
@Setter
@ToString
@ApiModel("分类信息响应实体类")
public class BpCategoryRespVo {

    @ApiModelProperty(value = "主键id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String categoryCode;

    @ApiModelProperty(value = "上级分类编号")
    private Long parentId;

    @ApiModelProperty("所有父类节点id集合")
    private List<Long> parentIds;

    @ApiModelProperty(value = "分类名称")
    private String categoryName;

    /**
     * 关联类型 0-供货商 1-承运商 2-服务商
     */
    @ApiModelProperty(value = "关联类型")
    private Integer objType;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty("子类目集合")
    private List<BpCategory> children;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("父节点名称")
    private String parentName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
