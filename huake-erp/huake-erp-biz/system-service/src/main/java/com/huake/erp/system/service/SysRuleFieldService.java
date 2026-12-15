package com.huake.erp.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysRuleField;
import com.huake.erp.system.dao.SysRuleFieldMapper;
import org.springframework.stereotype.Service;

/**
 * 系统：菜单-字段配置(SysMenuFieldConfig)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Service("sysRuleFieldService")
public class SysRuleFieldService extends ServiceImpl<SysRuleFieldMapper, SysRuleField> {
}

