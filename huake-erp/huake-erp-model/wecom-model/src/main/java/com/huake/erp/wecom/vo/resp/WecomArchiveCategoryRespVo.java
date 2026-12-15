package com.huake.erp.wecom.vo.resp;

import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 企微业务伙伴档案分类漏斗响应。
 *
 * <p>字段与沟通接口BpCategory响应保持一致。</p>
 *
 * @author sunxk
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微业务伙伴档案分类漏斗响应")
public class WecomArchiveCategoryRespVo extends BaseModel {

    @ApiModelProperty("主键ID")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String categoryCode;

    @ApiModelProperty("上级分类编号")
    private Long parentId;

    @ApiModelProperty("分类名称")
    private String categoryName;

    @ApiModelProperty("关联类型")
    private Integer objType;

    @ApiModelProperty("是否是初始化数据")
    private Boolean initData;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("子类目集合")
    private List<WecomArchiveCategoryRespVo> children;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("父节点名称")
    private String parentName;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("排序")
    private Integer sort;
}
