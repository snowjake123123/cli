package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.crm.entity.CrmFollowupAction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 查询日聚合成功关联客户时的原业务人员。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Mapper
public interface CrmFollowupChatMapper {

    /**
     * 独立于客户分管保存首次关联时点及当时账号分管人，避免重新分配后补记旧沟通。
     */
    @InterceptorIgnore(tenantLine = "true")
    void rememberAssociations(@Param("customerId") Long customerId, @Param("createdAfter") Date createdAfter,
                              @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 新生成记录或刚关联客户的现有记录；已登记来源沿用首次成功时点。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmFollowupAction> selectAssociated(@Param("customerId") Long customerId, @Param("createdAfter") Date createdAfter,
                                            @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);
}
