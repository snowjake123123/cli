package com.huake.erp.product.vo.resp;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdHandbookCategory;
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
 * 产品手册信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-27
 */
@Getter
@Setter
@ToString
@ApiModel("产品手册信息响应实体类")
public class PdHandbookRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3486492965727893020L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("文件id")
    private Long fileId;

    @ApiModelProperty("文件编号")
    private String fileCode;

    @ApiModelProperty("文件名称")
    private String fileName;

    @ApiModelProperty("附件名称")
    private String fileRealName;

    @ApiModelProperty("启用禁用 0启用 1禁用 2回收站")
    private Integer status;

    @ApiModelProperty("文件类型名称")
    private Long fileTypeId;

    @ApiModelProperty("文件类型名称")
    private String fileTypeName;

    @ApiModelProperty("语言版本")
    private Integer languageVersion;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("分类信息")
    private List<PdHandbookCategory> categoryList;

    @ApiModelProperty("授权部门名称")
    private List<Long> authDeptIds;

    @ApiModelProperty("授权员工名称")
    private List<Long> authUserIds;

    @ApiModelProperty("用户")
    private List<SysUserListVo> users = CollUtil.newArrayList();

    @ApiModelProperty("部门")
    private List<SysDeptListVo> depts = CollUtil.newArrayList();

    /**
     * 文件详情信息
     */
    @ApiModelProperty("文件详情信息")
    @TableField(exist = false)
    private List<BizFileResp> fileResp;
}
