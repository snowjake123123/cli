package com.huake.erp.hr.vo.resp;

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
 * 面谈任务操作记录分页响应（GGXM-2771 重构 R-08；任务物理删除后记录保留，deleted 置灰依据）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkOperateRecordPageRespVo", description = "面谈任务操作记录分页响应")
public class HrTalkOperateRecordPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("操作记录id")
    private Long id;

    @ApiModelProperty("面谈任务id(跳转详情用)")
    private Long talkId;

    @ApiModelProperty("面谈编号(冗余,任务删除后仍展示)")
    private String code;

    @ApiModelProperty("任务是否已物理删除(true 编号置灰不可点)")
    private Boolean deleted;

    @ApiModelProperty("操作人姓名")
    private String operatorName;

    @ApiModelProperty("操作类型: 1 新增 2 修改 3 删除")
    private Integer operateType;

    @ApiModelProperty("操作类型名称")
    private String operateTypeName;

    @ApiModelProperty("操作详情(字段级多行: 字段名：前值 → 后值)")
    private String operateDetail;

    @ApiModelProperty("操作原因(取消/驳回原因,其他为空)")
    private String operateReason;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;
}
