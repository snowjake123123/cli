package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoConferenceUserDeptMapper;
import com.huake.erp.co.entity.CoConferenceUserDept;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-30
 */
@Service
public class CoConferenceUserDeptService extends ServiceImpl<CoConferenceUserDeptMapper, CoConferenceUserDept> {

    /**
     * 根据会议id获取参会人员id集合
     *
     * @param id 会议id
     * @return 参会人员id集合
     */
    public Set<Long> listUserIdsByConferenceId(Long id) {
        return baseMapper.listUserIdsByConferenceId(id);
    }
}
