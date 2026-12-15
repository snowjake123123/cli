package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysCodeRuleNumber;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2022-11-30
 */
@Mapper
public interface SysCodeRuleNumberMapper extends BaseMapper<SysCodeRuleNumber> {

    /**
     * @param billId
     * @param jsonArray
     */
    void insertCodeRuleNumber(@Param("billId") Integer billId, @Param("jsonObject") String jsonArray);

    SysCodeRuleNumber selectCodeNumberByBillId(@Param("billId") Integer billId, @Param("codePreview") String codePreview);

}
