package com.huake.erp.flashnote.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 声纹库里的一条（不含声纹特征：特征只在服务端用）。
 *
 * @author kian
 * @since 2026-11-20
 */
@Data
@ApiModel("声纹")
public class FlashNoteVoiceprintResp implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("声纹 id")
    private Long id;

    @ApiModelProperty("归属用户（外部人员为空）")
    private Long userId;

    @ApiModelProperty("姓名")
    private String userName;

    @ApiModelProperty("部门")
    private String deptName;

    @ApiModelProperty("累计取样秒数")
    private Integer sampleSec;

    @ApiModelProperty("最近一次取样来自哪条云记（朗读的为空）")
    private Long sourceNoteId;

    @ApiModelProperty("首次登记时间 yyyy-MM-dd HH:mm:ss")
    private String createTime;

    @ApiModelProperty("最近一次登记或校准的时间 yyyy-MM-dd HH:mm:ss")
    private String updateTime;

    @ApiModelProperty("首次登记后是否又取过样（再次朗读或从云记发言人登记）")
    private Boolean calibrated;
}
