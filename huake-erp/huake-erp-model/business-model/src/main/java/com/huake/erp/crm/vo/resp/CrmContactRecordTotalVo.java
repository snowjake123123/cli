package com.huake.erp.crm.vo.resp;

import com.google.common.collect.Lists;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * 数据统计封装类
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Getter
@Setter
@ApiModel(value = "CrmContactRecordTotalVo", description = "CrmContactRecordTotalVo对象")
public class CrmContactRecordTotalVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("显示名称")
    private List<String> nameList;

    @ApiModelProperty("总数")
    private List<Long> valueList;


    /**
     * 增加一个名称
     *
     * @param value 名称
     */
    public void addName(String value) {
        if (Objects.isNull(nameList)) {
            nameList = Lists.newArrayList();
        }
        nameList.add(value);
    }

    /**
     * 增加一个总数
     *
     * @param value 数量
     */
    public void addValue(Long value) {
        if (Objects.isNull(valueList)) {
            valueList = Lists.newArrayList();
        }
        valueList.add(value);
    }
}
