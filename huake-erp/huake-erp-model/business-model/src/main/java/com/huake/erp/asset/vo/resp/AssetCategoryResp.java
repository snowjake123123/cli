package com.huake.erp.asset.vo.resp;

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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 资产分类分页/详情响应
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryResp", description = "资产分类分页/详情响应")
public class AssetCategoryResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String billCode;

    @ApiModelProperty("分类名称")
    private String categoryCnName;

    @ApiModelProperty("分类英文名称")
    private String categoryEnName;

    @ApiModelProperty("上级分类id，0=一级")
    private Long parentId;

    @ApiModelProperty("上级分类名称，一级分类固定为「资产目录」")
    private String parentName;

    @ApiModelProperty("层级 1/2/3")
    private Integer level;

    @ApiModelProperty("同级排序")
    private Integer sort;

    @ApiModelProperty("状态 0启用 1停用")
    private Integer status;

    @ApiModelProperty("是否初始化数据")
    private Boolean isInit;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新人姓名")
    private String updateName;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("授权部门名称，无授权行时为「全部」")
    private String authDeptName;

    @ApiModelProperty("授权员工名称，无授权行时为「全部」")
    private String authUserName;

    @ApiModelProperty("授权部门id集合")
    private List<Long> authDeptIds;

    @ApiModelProperty("授权员工id集合")
    private List<Long> authUserIds;

    @ApiModelProperty("授权部门集合")
    private List<SysDeptListVo> deptAuthList = new ArrayList<>();

    @ApiModelProperty("授权员工集合")
    private List<SysUserListVo> userAuthList = new ArrayList<>();
}
