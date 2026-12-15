package com.huake.erp.crm.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * 客户明细信息返回
 *
 * @author heyangyang
 * @since 2022-12-01
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "客户详细信息返回")
public class CrmCustomerDetailRespVo extends CrmCustomerDetail implements Serializable {

    /**
     * 主营行业id集合
     */
    @Size(max = 5, message = "{Size.CrmCustomerDetailRespVo.industryIds}")
    @ApiModelProperty(value = "主营行业集合")
    private List<Long> industryIds;

    /**
     * 主营行业名称集合
     */
    @ApiModelProperty(value = "主营行业名称集合")
    private List<String> industryNames;

    /**
     * 证件类型名称0
     */
    @ApiModelProperty("证件类型名称")
    private String certificatesTypeName;

    /**
     * 常用港口名称
     */
    @ApiModelProperty("常用港口名称")
    private String harboursName;

    /**
     * 新增主营行业id
     *
     * @param industryId 主营行业id
     */
    public void addIndustryId(Long industryId) {
        if (Objects.isNull(industryIds)) {
            industryIds = Lists.newArrayList();
        }
        industryIds.add(industryId);
    }

    /**
     * 新增主营行业名称
     *
     * @param industryName 主营行业名称
     */
    public void addIndustryName(String industryName) {
        if (Objects.isNull(industryNames)) {
            industryNames = Lists.newArrayList();
        }
        industryNames.add(industryName);
    }

}
