package com.huake.erp.mail.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.mail.entity.MailTemplate;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailTemplateVo", description = "MailTemplateVo 对象")
public class MailTemplateVo extends MailTemplate {

    @Serial
    private static final long serialVersionUID = 3812650363634137155L;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("使用部门")
    private String deptNames;

    @ApiModelProperty("使用角色")
    private String roleNames;

    @ApiModelProperty("文件入参对象")
    @TableField(exist = false)
    private BizFileReq fileReq;

    @ApiModelProperty("文件出参对象")
    private List<BizFileResp> fileResp;


}
