package com.huake.erp.co.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.DeptIdName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 纪要/决议/复盘 列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("纪要、决议、复盘 列表响应实体类")
public class CoConferenceRelatedItemsPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 7478847067354474422L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("编号")
    private String code;

    @ApiModelProperty("签发状态")
    private Integer status;

    @ApiModelProperty("会议id")
    private Long conferenceId;

    @ApiModelProperty("会议编号")
    private String conferenceCode;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @ApiModelProperty("会议类型id")
    private Long conferenceType;

    @ApiModelProperty("会议类型名称")
    private String conferenceTypeName;

    @ApiModelProperty(value = "主持人id", hidden = true)
    private Long moderatorId;

    @ApiModelProperty("主持人姓名")
    private String moderatorName;

    @ApiModelProperty(value = "参会部门", hidden = true)
    private List<DeptIdName> deptList;

    @ApiModelProperty("参会部门")
    private String deptName;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("签发人id")
    private Long signerBy;

    @ApiModelProperty("签发人姓名")
    private String signerName;

    @ApiModelProperty("签发日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date signerTime;

    @ApiModelProperty("用户或部门id")
    private Long userOrDeptId;

}
