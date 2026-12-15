package com.huake.erp.co.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 会议关联项新增/修改请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString
@ApiModel("会议关联项新增、修改请求参数实体类")
public class CoConferenceRelatedItemsUpsertVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -921602266311172042L;

    @ApiModelProperty("纪要决议复盘id，新增或新增并签发不传，修改或修改并签发传")
    private Long id;

    @ApiModelProperty("编号")
    private String code;

    @ApiModelProperty("文件类型;枚举：1：纪要2：决议3：复盘")
    private Integer docType;

    @ApiModelProperty(value = "签发状态", hidden = true)
    private Integer status;

    @NotNull(message = "{NotNull.CoConferenceRelatedItemsUpsertVo.conferenceId}")
    @ApiModelProperty("会议id")
    private Long conferenceId;

    @ApiModelProperty("会议主题")
    private String conferenceTheme;

    @ApiModelProperty("内容")
    private String content;

    @ApiModelProperty(value = "签发人", hidden = true)
    private Long signerBy;

    @ApiModelProperty(value = "签发人姓名", hidden = true)
    private String signerName;

    @ApiModelProperty(value = "电子签章", hidden = true)
    private Long eSignature;

    @ApiModelProperty(value = "电子签章", hidden = true)
    private String eSignaturePath;

    @ApiModelProperty(value = "签发日期", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date signerTime;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

}
