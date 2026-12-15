package com.huake.erp.follower.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 跟单配置修改记录响应VO
 *
 * @author system
 * @since 2026-04-15
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "FollowerConfigLogRespVo", description = "跟单配置修改记录响应VO")
public class FollowerConfigLogRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("订单类型：1-内销跟单，2-出口跟单，3-供货制单，4-采购制单，5-物流制单")
    private Integer orderType;

    @ApiModelProperty("跟单配置ID")
    private Long configId;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作人名称")
    private String operatorName;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operationTime;

    @ApiModelProperty("变更前版本号")
    private Integer beforeVersion;

    @ApiModelProperty("变更后版本号")
    private Integer afterVersion;

    @ApiModelProperty("变更内容(JSON)")
    private String changeContent;
}
