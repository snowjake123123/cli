package com.huake.erp.model.system.vo.resp;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 业务附件信息
 *
 * @author wangkai
 * @since 2023-04-10
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "业务附件信息")
public class BizFileResp extends SysFile {

    @Serial
    private static final long serialVersionUID = 6192874103821476664L;
    /**
     * 文件关联表主键id
     */
    @ApiModelProperty(value = "关联ID")
    @JsonProperty("id")
    private Long relatedId;
    /**
     * 业务关联id
     */
    @ApiModelProperty(value = "业务关联id")
    private Long objId;

    /**
     * 业务关联类型
     */
    @ApiModelProperty(value = "业务关联类型")
    private Long objType;

    @ApiModelProperty(value = "业务类型枚举 FileBizTypeEnum")
    private Integer bizType;

    @ApiModelProperty(value = "业务上传文件名")
    private String fileName;

    @ApiModelProperty(value = "业务外部文件名称")
    private String objFileName;

    @ApiModelProperty(value = "辅助资料ID")
    private Long auxId;

    @ApiModelProperty(value = "辅助资料名称")
    private String auxName;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "是否主图")
    private Integer isMain;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建人id")
    private Long createBy;
    private Long orgId;

    @Override
    public String getFileRealName() {
        if (CharSequenceUtil.isBlank(super.getFileRealName()) && CharSequenceUtil.isNotBlank(objFileName)) {
            return objFileName;
        } else {
            return super.getFileRealName();
        }
    }
}
