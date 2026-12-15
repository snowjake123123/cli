package com.huake.erp.file.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 历史附件修复结果，不返回异常原始 Key 或服务端异常信息。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
@Getter
@Setter
@ApiModel(description = "历史附件修复结果")
public class FileHistoryRepairRespVo {

    /**
     * 本次指定的文件 ID。
     */
    @ApiModelProperty("文件ID")
    private Long fileId;

    /**
     * 原文件删除状态，0 未删除、1 已删除；修复不改变该状态。
     */
    @ApiModelProperty("原删除状态：0未删除、1已删除")
    private Integer deleteFlag;

    /**
     * 0：无需修复；1：预览可修复；2：修复成功；3：修复失败。
     */
    @ApiModelProperty("状态：0无需修复、1预览可修复、2修复成功、3修复失败")
    private Integer status;

    /**
     * 失败的国际化错误码，其他状态为空。
     */
    @ApiModelProperty("失败错误码")
    private Integer errorCode;

    /**
     * OSS 错误标识，如 NoSuchKey、BadRequest；不包含异常正文。
     */
    @ApiModelProperty("OSS错误标识")
    private String ossErrorCode;

    /**
     * OSS 请求标识，便于定位失败请求。
     */
    @ApiModelProperty("OSS请求ID")
    private String ossRequestId;

    /**
     * 修复后的显示名称，预览时为建议名称。
     */
    @ApiModelProperty("文件名")
    private String fileName;

    /**
     * 修复后的文件后缀，无法识别且原后缀异常时使用 bin。
     */
    @ApiModelProperty("文件后缀")
    private String fileExt;

    /**
     * 当前访问地址；预览尚未创建目标对象，不返回目标访问地址。
     */
    @ApiModelProperty("访问地址，预览时为空")
    private String filePath;
}
