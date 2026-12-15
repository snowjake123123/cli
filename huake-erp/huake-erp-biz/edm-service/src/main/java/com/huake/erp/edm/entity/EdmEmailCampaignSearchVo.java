package com.huake.erp.edm.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class EdmEmailCampaignSearchVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -2493125384521861297L;
    private List<Long> ids;

    @ApiModelProperty("国家")
    private String[] country;

    @ApiModelProperty("状态集合: 0 草稿箱 1 进行中 2 已完成 ")
    private Integer[] sendStatus;

    @ApiModelProperty(value = "开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
    private Integer[] openStatus;
    private Integer[] clickStatus;
    private Integer[] deliveryStatus;
    private Integer[] probeFeedback;
}
