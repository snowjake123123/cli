package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 面谈动态评论分页响应（GGXM-2771 重构 R-04）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkCommentPageRespVo", description = "面谈动态评论分页响应")
public class HrTalkCommentPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 评论id */
    @ApiModelProperty("评论id")
    private Long id;

    /** 评论人账号id(删除按钮依据) */
    @ApiModelProperty("评论人账号id(删除按钮依据)")
    private Long userId;

    /** 评论人姓名 */
    @ApiModelProperty("评论人姓名")
    private String userName;

    /** 评论人头像访问路径(未设置头像为空，前端回落默认头像) */
    @ApiModelProperty("评论人头像访问路径(未设置头像为空，前端回落默认头像)")
    private String avatarPath;

    /** 评论内容 */
    @ApiModelProperty("评论内容")
    private String content;

    /** 内容类型: 1 动态 2 评论 */
    @ApiModelProperty("内容类型: 1 动态 2 评论")
    private Integer commentType;

    /** 父级评论id(顶层评论为空) */
    @ApiModelProperty("父级评论id(顶层评论为空)")
    private Long parentId;

    /** 评论时间 */
    @ApiModelProperty("评论时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;
}
