package com.huake.erp.mail.vo;

import cn.hutool.core.lang.Tuple;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 邮件全字段VO
 *
 * @author xiaokang
 * @since 2024-01-16
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailAllFieldVo", description = "邮件全字段VO")
public class MailAllFieldVo extends MailDetailVo {

    @Serial
    private static final long serialVersionUID = -10730186880629205L;

    @ApiModelProperty("邮箱账号")
    private String accountNo;

    @ApiModelProperty("邮件References")
    private String references;

    @ApiModelProperty("邮件附件")
    @JsonIgnore
    private List<Tuple> tuples = new ArrayList<>();

    @ApiModelProperty("是否包含内嵌附件")
    private Boolean hasCidAttachment = false;

    @ApiModelProperty("内嵌附件 k=contentID, v=fileName")
    private Map<String, String> cidAttachment = new HashMap<>();

}

