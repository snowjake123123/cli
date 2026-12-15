package com.huake.erp.workflow.dao;

import com.huake.erp.workflow.dao.dto.CustomFormFieldColumnDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 自定义表单字段只读查询
 *
 * @author 杨海生
 * @since 2026-04-09
 */
@Mapper
public interface CustomFormFieldMapper {

    /**
     * 判断当前单据ID是否为自定义表单ID
     *
     * @param formId 自定义表单ID
     * @param orgId  组织ID
     * @return 数量
     */
    Long countCustomFormByFormId(@Param("formId") Long formId, @Param("orgId") Long orgId);

    /**
     * 判断当前单据ID是否为自定义表单历史版本ID
     *
     * @param historyId 历史版本ID
     * @param orgId     组织ID
     * @return 数量
     */
    Long countCustomFormByHistoryId(@Param("historyId") Long historyId, @Param("orgId") Long orgId);

    /**
     * 查询表单当前激活的历史版本ID
     *
     * @param formId 自定义表单ID
     * @param orgId  组织ID
     * @return 历史版本ID
     */
    Long selectActiveHistoryId(@Param("formId") Long formId, @Param("orgId") Long orgId);

    /**
     * 按历史版本查询字段列表
     *
     * @param historyId 历史版本ID
     * @param orgId     组织ID
     * @return 字段列表
     */
    List<CustomFormFieldColumnDto> selectFieldListByHistoryId(@Param("historyId") Long historyId, @Param("orgId") Long orgId);
}
