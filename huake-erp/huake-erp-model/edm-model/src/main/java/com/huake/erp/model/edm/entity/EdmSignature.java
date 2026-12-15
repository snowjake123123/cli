package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "edm_signature")
@ApiModel(description = "签名实体类")
public class EdmSignature extends BaseModel {

    @Serial
    private static final long serialVersionUID = 3413233328000056270L;

    @ApiModelProperty(value = "签名ID")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmSignature.id}")
    private Long id;

    @ApiModelProperty(value = "签名名称")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.EdmSignature.name}")
    @NotNull(message = "{NotNull.EdmSignature.name}")
    private String name;

    @ApiModelProperty(value = "签名内容（建议使用HTML格式存储）")
    private String content;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty("附件入参信息")
    @TableField(exist = false)
    private BizFileReq fileReq;

    @ApiModelProperty("附件出参信息")
    @TableField(exist = false)
    private List<BizFileResp> fileResp;

}
