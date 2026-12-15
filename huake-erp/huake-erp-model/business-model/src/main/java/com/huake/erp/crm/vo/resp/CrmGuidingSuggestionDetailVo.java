package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.entity.CrmGuidingSuggestion;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 指导建议详情页面返回数据
 *
 * @author heyangyang
 * @since 2023-04-18
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmGuidingSuggestionDetailVo", description = "CrmGuidingSuggestionDetailVo")
@NoArgsConstructor
@AllArgsConstructor
public class CrmGuidingSuggestionDetailVo extends CrmGuidingSuggestion implements Serializable {

    /**
     * 分管人列表
     */
    @ApiModelProperty(value = "分管人列表")
    List<CrmGuidingSuggestionChargeUserRespVo> chargeUserList;

    @ApiModelProperty(value = "指导时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

}
