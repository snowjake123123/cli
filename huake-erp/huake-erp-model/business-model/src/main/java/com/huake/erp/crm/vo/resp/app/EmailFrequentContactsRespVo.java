package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 移动端常用联系人返回
 *
 * @author heyangyang
 * @since 2024-01-17
 */

@Getter
@Setter
@ToString
@ApiModel(value = "EmailFrequentContactsRespVo", description = "联系人返回信息")
public class EmailFrequentContactsRespVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 名称
     */
    @ApiModelProperty("名称")
    private String name;

    /**
     * 类型 58 客户档案  59 供货商 60 承运商 61 服务商 52 员工档案
     */
    @ApiModelProperty("类型 58 客户档案  59 供货商 60 承运商 61 服务商 52 员工档案")
    private Integer type;

    /**
     * 邮箱
     */
    @ApiModelProperty("邮箱")
    private String mail;

    /**
     * 邮箱昵称
     */
    @ApiModelProperty("邮箱昵称")
    private String nickname;


}
