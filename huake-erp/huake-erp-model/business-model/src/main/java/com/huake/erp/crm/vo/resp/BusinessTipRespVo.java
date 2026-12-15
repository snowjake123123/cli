package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 邮件提示数据返回
 *
 * @author heyangyang
 * @since 2023-10-20
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BusinessTipRespVo", description = "BusinessTipRespVo提示信息对象")
public class BusinessTipRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8609373877576713927L;

    /**
     * 邮件后缀
     */
    @ApiModelProperty("邮件后缀")
    private String mail;

    /**
     * 档案集合
     */
    @ApiModelProperty("档案集合")
    private List<BusinessArchiveRespVo> archives = new ArrayList<>();

    public void addArchive(BusinessArchiveRespVo archive) {
        if (archive != null) {
            this.archives.add(archive);
        }
    }
}
