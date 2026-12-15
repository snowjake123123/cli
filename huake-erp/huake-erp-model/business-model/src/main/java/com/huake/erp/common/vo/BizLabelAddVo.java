package com.huake.erp.common.vo;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.entity.BizLabelRelation;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BizLabelAddVo", description = "标签添加参数")
public class BizLabelAddVo {
    private Long objId;
    private Integer objType;
    private List<BizLabelRelation> labels;

    public BizLabelAddVo withObjId(Long objId) {
        this.objId = objId;
        return this;
    }

    public BizLabelAddVo withObjType(Integer objType) {
        this.objType = objType;
        return this;
    }

    public BizLabelAddVo withLabels(List<BizLabelRelation> labels) {
        if (CollUtil.isNotEmpty(labels)) {
            labels.forEach(label -> {
                label.setObjId(objId);
                label.setObjType(objType);
            });
        }
        this.labels = labels;
        return this;
    }
}
