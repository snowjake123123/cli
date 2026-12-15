package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 档案联系人VO
 *
 * @author xiaokang
 * @since 2024-04-28
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("档案联系人VO")
public class SysContactSimpleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 562464012911214282L;

    @ApiModelProperty("档案id")
    private Long moduleId;

    @ApiModelProperty("档案类型")
    private String moduleName;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty(value = "常用邮箱")
    private String commonMail;

    @ApiModelProperty(value = "备用邮箱")
    private String alternativeMail;

    @ApiModelProperty(value = "是否默认联系人")
    private Integer isDefault;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "创建时间")
    private Date updateTime;
}
