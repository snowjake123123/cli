package com.huake.erp.mail.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailTemplateReqVo", description = "邮件模板查询入参 对象")
public class MailTemplateReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 296628347086625537L;

    @ApiModelProperty("模板类型 0-公司级 1-个人")
    private Integer templateType;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty(value = "创建日期排序 asc 升序  desc降序")
    private String createTimeSort;

    @ApiModelProperty(value = "使用频率排序 asc 升序  desc降序")
    private String useFrequencySort;

}
