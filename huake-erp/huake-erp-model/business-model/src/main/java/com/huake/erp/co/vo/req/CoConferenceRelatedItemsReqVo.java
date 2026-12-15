package com.huake.erp.co.vo.req;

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
 * 纪要/决议/复盘 查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("纪要、决议、复盘 查询参数实体类")
public class CoConferenceRelatedItemsReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7264159791049391845L;

    @ApiModelProperty("文件类型;枚举：1：纪要2：决议3：复盘")
    private Integer docType;

    @ApiModelProperty("签发状态")
    private List<Integer> signerStatuses;

    @ApiModelProperty("会议类型")
    private List<Long> conferenceType;

    @ApiModelProperty("主持人")
    private List<Long> userIds;

    @ApiModelProperty("参会部门")
    private List<Long> deptIds;

    @ApiModelProperty("创建人")
    private List<Long> createBy;

    @ApiModelProperty("签发人")
    private List<Long> signerBy;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("创建时间排序标识 desc|asc")
    private String createTimeSort;

    @ApiModelProperty("签发时间排序标识 desc|asc")
    private String signerTimeSort;

}
