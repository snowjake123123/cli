package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户往来附件返回数据
 *
 * @author heyangyang
 * @since 2024-04-24
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
public class CrmAttachmentPageRespVo implements Serializable {

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("附件id")
    private Long fileId;

    @ApiModelProperty("附件名称")
    private String fileRealName;

    @ApiModelProperty("文件路径")
    private String filePath;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private String createUser;

    @ApiModelProperty("来源 0 上传附件 1 联系记录 2 接收邮件 3 发送邮件")
    private Integer source;
}
