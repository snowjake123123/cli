package com.huake.erp.model.workflow.vo.dto;

import com.huake.erp.model.workflow.entity.PcsHiEvent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;
import java.util.List;

/**
 * 流程提交参数
 *
 * @author wangkai
 * @since 2023-07-04
 */
@Data
@Accessors(chain = true)
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PcsSubmitParam {
    /**
     * 流程ID
     */
    private Long modelId;
    /**
     * 发起用户ID
     */
    private Long userId;

    /**
     * 制单人ID
     */
    private Long preparedBy;

    /**
     * 制单人名称
     */
    private String preparedName;

    /**
     * 部门ID(单据中的部门)
     */
    private Long deptId;

    /**
     * 部门名称(单据中的部门)
     */
    private String deptName;

    /**
     * 单据日期
     */
    private Date billDate;

    /**
     * 单据ID
     */
    private Long formId;
    /**
     * 单据代码
     */
    private String formCode;
    /**
     * 单据名称
     */
    private String billName;
    /**
     * 单据类型
     */
    private Integer billType;
    /**
     * 源单据类型
     */
    private Integer sourceBillType;
    /**
     * 表单数据
     * 注意：参数bizFormData仅存储单层的常用类型数据，对于嵌套包含的自定义对象以及数组等不予存储
     * 支持的数据类型参考 FormDataUtil.FIELD_TYPES
     */
    private Object bizFormData;
    /**
     * 内置事件
     */
    private List<PcsHiEvent> eventList;

    /**
     * 当单据未开启审核时，自动回调审核通过方法
     * true-自动回调, false-不自动回调
     */
    @Builder.Default
    private boolean autoAgreeIfNoApprove = true;

    /**
     * 提交时是否自动更新业务表单的流程状态
     */
    @Builder.Default
    private boolean autoUpdateBizFormFlowState = true;

    /**
     * 业务表参数
     */
    private PcsSubmitFlowStateParam flowStateParam;
}
