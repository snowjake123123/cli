package com.huake.erp.business.vo.req.inq;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.Map;
import java.util.Objects;

/**
 * 局部数据修改
 *
 * @author heyangyang
 * @since 2026-01-10
 */

@Getter
@Setter
@ToString
public class EditPartialVo implements Serializable {

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "前端传的字段键值对：key=前端字段key，value=字段值")
    @NotEmpty(message = "{NotEmpty.EditPartialVo.fieldMap}")
    private Map<String, Object> fieldMap;

    /**
     * 报价行新增或修改时提交的SKU附件。
     */
    @ApiModelProperty(value = "新增或修改报价行时的SKU附件")
    private BizFileReq fileReq;

    public Map<String, Object> getFieldMap() {
        for (Map.Entry<String, Object> entry : fieldMap.entrySet()) {
            Object value = entry.getValue();
            String fieldValue = Objects.nonNull(value) ? value.toString() : null;
            entry.setValue(CharSequenceUtil.isBlank(fieldValue) ? null : value);
        }
        return fieldMap;
    }


}
