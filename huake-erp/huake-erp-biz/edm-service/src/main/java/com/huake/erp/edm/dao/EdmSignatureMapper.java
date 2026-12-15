package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.entity.EdmSignature;
import com.huake.erp.model.edm.vo.EdmSignaturePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EdmSignatureMapper extends BaseMapper<EdmSignature> {
    Page<EdmSignature> getPage(Page<EdmMailAccount> page, @Param("pageVo") EdmSignaturePageVo edmSignaturePageVo);
}
