package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 库存补修按模式、类型、阶段、状态和问题分类统计。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("库存补修按模式、类型、阶段、状态和问题分类统计。")
public class InventoryRepairReasonStatRespVo {
    /**
     * 模式：0预检，1执行；两种模式独立统计。
     */
    @ApiModelProperty("模式：0预检，1执行；两种模式独立统计。")
    private Integer mode;

    /**
     * 补修类型：1至8；不与其他类型同号对象合并。
     */
    @ApiModelProperty("补修类型：1至8；不与其他类型同号对象合并。")
    private Integer repairType;

    /**
     * 补修阶段；不同阶段分别计数。
     */
    @ApiModelProperty("补修阶段；不同阶段分别计数。")
    private Integer step;

    /**
     * 对象状态：1已修正、2正确跳过、3阻塞、4失败、5待核对、6预检差异。
     */
    @ApiModelProperty("对象状态：1已修正、2正确跳过、3阻塞、4失败、5待核对、6预检差异。")
    private Integer status;

    /**
     * 问题分类错误码；旧记录缺少issues时回退reason_code。
     */
    @ApiModelProperty("问题分类错误码；旧记录缺少issues时回退reason_code。")
    private String code;

    /**
     * 该分类的去重对象数；同对象重复同类问题只计一次。
     */
    @ApiModelProperty("该分类的去重对象数；同对象重复同类问题只计一次。")
    private Long objectCount;

    /**
     * 该分类中状态3的去重阻塞对象数。
     */
    @ApiModelProperty("该分类中状态3的去重阻塞对象数。")
    private Long blockedObjectCount;

    /**
     * 该分类中状态4的去重失败对象数。
     */
    @ApiModelProperty("该分类中状态4的去重失败对象数。")
    private Long failedObjectCount;

}
