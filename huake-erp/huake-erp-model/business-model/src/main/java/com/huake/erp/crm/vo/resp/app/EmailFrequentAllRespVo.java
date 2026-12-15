package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 所有用户返回数据
 *
 * @author heyangyang
 * @since 2024-01-22
 */
@Getter
@Setter
@ToString
@ApiModel(value = "EmailFrequentAllRespVo", description = "所有用户返回数据")
public class EmailFrequentAllRespVo {

    /**
     * 分组
     */
    @ApiModelProperty("分组")
    private String groupName;

    /**
     * 联系人
     */
    @ApiModelProperty("联系人")
    private List<EmailFrequentAllContactsRespVo> contacts;

}
