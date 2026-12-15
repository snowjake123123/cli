package com.huake.erp.co.vo.resp;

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
 * 会议关联项列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议关联项列表响应实体类")
public class CoConferenceRelationListVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3985311334667148052L;

    @ApiModelProperty("文件关联表related表id")
    private Long id;

    @ApiModelProperty("关联项id")
    private Long relationId;

    @ApiModelProperty("关联项编号")
    private String relationCode;

    @ApiModelProperty("关联项内容")
    private String relationContent;

    @ApiModelProperty("关联项类型 1：纪要2：决议3：复盘4：任务5：计划6：目标7：附件")
    private Integer relationType;

    @ApiModelProperty("关联项状态")
    private Boolean relationStatus;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("附件大小")
    private String fileRealName;

    @ApiModelProperty("附件大小")
    private String fileSize;

    @ApiModelProperty("文件类型")
    private String fileExt;

    @ApiModelProperty("文件路径")
    private String filePath;

    @ApiModelProperty("辅助资料ID")
    private Long auxId;

    @ApiModelProperty("辅助资料名称")
    private String auxName;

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

    @ApiModelProperty(value = "业务外部文件名称")
    private String objFileName;

}
