package com.huake.erp.mail.vo.folder;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 邮件文件夹查询请求VO
 *
 * @author sunxk
 * @since 2025-01-08
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "MailFolderReqVo", description = "邮件文件夹查询请求VO")
public class MailFolderReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 5829834698271305256L;

    @ApiModelProperty("关键字搜索")
    private String keyword;

    @ApiModelProperty("邮箱账户ID")
    private Long accountId;

    @ApiModelProperty("文件夹类型")
    private Integer folderType;

    @ApiModelProperty("文件夹类型列表")
    private List<Integer> folderTypeList;

    @ApiModelProperty("文件夹状态")
    private Integer folderStatus;

    @ApiModelProperty("文件夹状态列表")
    private List<Integer> folderStatusList;

    @ApiModelProperty("组织ID")
    private Long orgId;
}