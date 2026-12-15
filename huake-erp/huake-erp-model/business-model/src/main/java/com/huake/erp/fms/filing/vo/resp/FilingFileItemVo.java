package com.huake.erp.fms.filing.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 退税备案库报关资料查看弹框文件项（附件名称/上传时间/上传人，两页面共用，R-18b）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FilingFileItemVo", description = "退税备案库报关资料查看弹框文件项")
public class FilingFileItemVo {

    @ApiModelProperty("附件 ID")
    private Long fileId;

    @ApiModelProperty("附件名称，高亮可预览")
    private String fileName;

    @ApiModelProperty("附件预览地址，文件不可用时为空")
    private String filePath;

    @ApiModelProperty("上传时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date uploadTime;

    @ApiModelProperty("上传人姓名")
    private String uploadByName;
}
