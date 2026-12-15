package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 收发邮件提示信息
 *
 * @author heyangyang
 * @since 2026-07-10
 */

@Getter
@Setter
public class BusinessTipArchiveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4411662786227691189L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /** 内部用于校验档案所属组织。 */
    @JsonIgnore
    private Long orgId;

    /**
     * 档案名称
     */
    @ApiModelProperty("档案名称")
    private String name;

    /**
     * 类型 0 供货商 1 承运商 2 服务商 3 客户
     */
    @ApiModelProperty("类型")
    private Integer type;

    /**
     * 客户职位
     */
    @ApiModelProperty("客户位置")
    private Integer customerPosition;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty("回收站类型：0 正常数据 1 回收站数据")
    private Integer recycleType;


    /**
     * 分管人
     */
    @ApiModelProperty("分管人")
    private String chargeUserName;

    /**
     * 联系人
     */
    @ApiModelProperty("联系人")
    private String contactName;

}
