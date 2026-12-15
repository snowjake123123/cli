package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 联系人联系方式字段值关联表(ContactTypeFiledValue)表数据库访问层
 *
 * @author kimi
 * @since 2023-09-08
 */
@Mapper
public interface ContactTypeFiledValueMapper extends BaseMapper<ContactTypeFiledValue> {


    int insertBatch(@Param("list") List<ContactTypeFiledValue> filedValueList);

    @InterceptorIgnore(tenantLine = "true")
    List<ContactTypeFiledValue> selectListByContactIds(@Param("contactIds") List<Long> contactIds);

    List<ContactTypeFiledValue> getDuplicateContactTypeFiledValue(@Param("values") List<ContactTypeFiledValue> contactTypeFiledValues,
                                                                  @Param("ignoreContactIds") Set<Long> ignoreContactIds,
                                                                  @Param("orgId") Long orgId,
                                                                  @Param("moduleName") String moduleName,
                                                                  @Param("excludeModuleId") Long excludeModuleId);

    int deleteBatchByContactIds(@Param("contactIds") List<Long> contactIds);

    int batchReplaceImportVo(@Param("list") List<ContactTypeFiledValue> contactTypeFiledValues);

    Long countContactTypeFiledValue(@Param("reqVo") ContactTypeFiledValue contactTypeFiledValue, @Param("excludeModuleId") Long excludeModuleId);
}

