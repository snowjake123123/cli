package com.huake.erp.message.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-03-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class MessageRecordVo extends PageVO {


    @ApiModelProperty(value = "消息类型")
    private List<Integer> messageType;

    @ApiModelProperty(value = "消息发送时间排序 默认 desc:降序 asc:升序 ")
    private String createTimeSort = "desc";

    @ApiModelProperty("是否回收")
    @NotNull(message = "{NotNull.MessageRecordVo.isRecycle}")
    private Boolean isRecycle = false;

    @ApiModelProperty("是否已读")
    private Boolean isRead;

    @ApiModelProperty(value = "消息接收者id", hidden = true)
    private Long userId;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("组织id列表")
    private List<Long> orgIdList;

    @ApiModelProperty("语言版本")
    private String lang;

}
