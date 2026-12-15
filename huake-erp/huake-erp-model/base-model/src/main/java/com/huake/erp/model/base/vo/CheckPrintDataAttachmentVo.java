package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.apache.commons.compress.utils.Lists;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("id与对应参数value 格式的返回参数")
public class CheckPrintDataAttachmentVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1230006515934975226L;


    @ApiModelProperty("是否包含附件文件，true：是  false：否")
    private Boolean hasAttachment;

    @ApiModelProperty("损坏文件名称")
    private List<String> corruptFileNames;


    public static CheckPrintDataAttachmentVo defaultCheckAttachmentVo() {
        CheckPrintDataAttachmentVo vo = new CheckPrintDataAttachmentVo();
        vo.setHasAttachment(Boolean.FALSE);
        vo.setCorruptFileNames(Lists.newArrayList());
        return vo;
    }

}
