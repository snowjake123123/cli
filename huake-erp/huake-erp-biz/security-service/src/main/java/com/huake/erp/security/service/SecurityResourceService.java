package com.huake.erp.security.service;


import com.huake.erp.security.dao.SecurityResourceMapper;
import com.huake.erp.security.model.SecurityResource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author Liuzy
 */
@Service
public class SecurityResourceService {
    @Resource
    SecurityResourceMapper resourceMapper;

    public List<SecurityResource> findAllResource(Long tenantId) {
        return resourceMapper.findAllResource(tenantId);
    }
}
