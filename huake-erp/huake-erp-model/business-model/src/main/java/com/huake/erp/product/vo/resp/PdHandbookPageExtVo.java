package com.huake.erp.product.vo.resp;

import cn.hutool.core.collection.CollUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 产品手册列表扩展响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("产品手册列表扩展响应对象")
public class PdHandbookPageExtVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 643215761309501512L;


    private long total;

    private long size;

    private long current;

    @ApiModelProperty("产品手册列表")
    private List<PdHandbookPageVo> handbookPageVos = CollUtil.newArrayList();

    @ApiModelProperty("创建人列表")
    private Map<Long, String> createByMap;

}
