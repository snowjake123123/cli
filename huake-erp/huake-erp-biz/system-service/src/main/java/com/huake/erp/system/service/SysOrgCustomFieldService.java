package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysOrgCustomField;
import com.huake.erp.model.system.vo.resp.SysCustomFieldModuleVo;
import com.huake.erp.system.dao.SysOrgCustomFieldMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 公司自定义字段(SysOrgCustomField)表服务实现类
 *
 * @author wangkai
 * @since 2023-07-31
 */
@Service("sysOrgCustomFieldService")
public class SysOrgCustomFieldService extends ServiceImpl<SysOrgCustomFieldMapper, SysOrgCustomField> {

    /**
     * 查询单据的自定义字段
     *
     * @param billId 单据ID
     * @return list
     */
    public List<SysCustomFieldModuleVo> listFields(Long billId) {
        List<SysCustomFieldModuleVo> list = baseMapper.list(billId);
        list.forEach(m -> {
            if (CollUtil.isNotEmpty(m.getFieldList())
                    &&
                    (Objects.isNull(m.getFieldList().get(0))
                            || Objects.isNull(m.getFieldList().get(0).getId()))) {
                m.setFieldList(new ArrayList<>());
            }
        });
        return list;
    }

    /**
     * 保存字段
     *
     * @param field entity
     * @return 受影响行
     */
    public Integer saveField(SysOrgCustomField field) {
        field.setOrgId(SecurityUtil.getUser().getOrgId());
        saveOrUpdate(field);
        return 1;
    }

    /**
     * 删除字段
     *
     * @param id 主键
     * @return 受影响行
     */
    public Integer deleteField(Long id) {
        removeById(id);
        return 1;
    }
}

