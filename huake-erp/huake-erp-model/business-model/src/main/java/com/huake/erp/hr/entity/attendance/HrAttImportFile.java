package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 导入文件在批次内的顺序、MD5及解析状态。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName("hr_att_import_file")
@ApiModel("考勤导入文件")
public class HrAttImportFile implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改人ID", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    @Serial
    private static final long serialVersionUID = 1L;
    @ApiModelProperty("导入批次ID（hr_att_import_batch.id）")
    private Long batchId;
    @ApiModelProperty("文件上传顺序")
    private Integer fileSeq;
    /**
     * 上传时的来源文件名称，用于问题报告定位。
     */
    private String fileName;
    @ApiModelProperty("文件MD5")
    private String fileMd5;
    @ApiModelProperty("解析状态：1待处理 2解析中 3成功 4失败")
    private Integer parseStatus;
    @ApiModelProperty("解析失败原因")
    private String parseMessage;
}
