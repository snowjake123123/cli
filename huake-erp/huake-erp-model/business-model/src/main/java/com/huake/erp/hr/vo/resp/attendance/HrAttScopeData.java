package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 范围数据VO：封装单个范围对象数据。
 *
 * <p>equals/hashCode 只取「对象类型 + 对象ID」两个业务字段，因此可直接作为集合元素参与
 * 交集、差集等跨组声明比对；objectName 仅用于展示，不参与比较。</p>
 *
 * @author lwk
 * @since 2026-09-17
 */
@Getter
@Setter
@EqualsAndHashCode(of = {"objectId", "objectType"})
@ApiModel("范围数据VO")
public class HrAttScopeData {

    @ApiModelProperty("对象类型：1部门 2人员")
    private Integer objectType;

    @ApiModelProperty("对象ID（部门ID或用户ID）")
    private Long objectId;

    @ApiModelProperty("对象名称（通过联查返回，不存储快照）")
    private String objectName;
}