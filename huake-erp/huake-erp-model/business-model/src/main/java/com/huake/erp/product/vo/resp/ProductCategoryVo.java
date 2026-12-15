package com.huake.erp.product.vo.resp;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 产品分类返回对象
 *
 * @author jiangzc
 * @since 2023-02-02
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductCategoryVo", description = "产品分类返回对象")
public class ProductCategoryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8492903737367781539L;

    @ApiModelProperty(name = "分类id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String categoryCode;

    @ApiModelProperty(name = "产品分类中文名称")
    private String categoryCnName;

    @ApiModelProperty(name = "产品分类英文名称")
    private String categoryEnName;

    @ApiModelProperty(name = "上级分类id")
    private Long parentId;

    @ApiModelProperty(name = "上级分类")
    private String parentName;

    @ApiModelProperty(name = "备注")
    private String remarks;

    @ApiModelProperty("创建人")
    private String createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("授权部门名称")
    private String authDeptName;

    @ApiModelProperty("授权员工名称")
    private String authUserName;

    @ApiModelProperty("授权部门名称")
    private List<Long> authDeptIds;

    @ApiModelProperty("授权员工名称")
    private List<Long> authUserIds;

    @ApiModelProperty("用户")
    private List<SysUserListVo> users = CollUtil.newArrayList();

    @ApiModelProperty("部门")
    private List<SysDeptListVo> depts = CollUtil.newArrayList();


}
