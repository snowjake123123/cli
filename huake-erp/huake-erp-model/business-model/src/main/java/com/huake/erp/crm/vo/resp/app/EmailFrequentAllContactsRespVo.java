package com.huake.erp.crm.vo.resp.app;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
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
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EmailFrequentAllRespVo", description = "所有联系人返回信息")
public class EmailFrequentAllContactsRespVo extends EmailFrequentContactsRespVo implements Serializable {

    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    @JsonIgnore
    private String enName;

    /**
     * 首字母
     */
    @ApiModelProperty("首字母")
    @JsonIgnore
    private String initial;
}
