package com.huake.erp.file.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 文件管理分页参数
 *
 * @author zhangfan
 * @since 2024-05-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FileManagePageReqVo", description = "文件管理分页参数")
public class FileManagePageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1797945192975185295L;

    /**
     * 查询类型 0:全部文件 1：文件信息 2：附件信息
     */
    @ApiModelProperty("查询类型 0:全部文件 1：文件信息 2：附件信息")
    private Integer queryType;

    /**
     * 类型(漏斗查询)
     */
    @ApiModelProperty("类型(漏斗查询)")
    private List<Long> type;

    /**
     * 业务类型
     */
    @ApiModelProperty(value = "业务类型", hidden = true)
    private List<Integer> objTypeList;

    @ApiModelProperty(value = "开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("创建人")
    private List<Long> createIds;
}
