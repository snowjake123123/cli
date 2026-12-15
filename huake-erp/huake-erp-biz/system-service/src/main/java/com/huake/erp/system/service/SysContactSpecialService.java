package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.resp.ContactMailRespVo;
import com.huake.erp.system.dao.SysContactSpecialMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * 联系人特殊服务类
 *
 * @author heyangyang
 * @since 2025-02-28
 */
@Service
public class SysContactSpecialService extends ServiceImpl<SysContactSpecialMapper, SysContact> {

    /**
     * 根据发件id查找对应的收件人匹配联系人信息并获取联系人姓名
     *
     * @param mailIds 发邮件id集合
     * @return 联系人信息
     */
    public List<ContactMailRespVo> selectContactBySendMailIds(Set<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return Lists.newArrayList();
        }
        return this.baseMapper.selectContactBySendMailIds(SecurityUtil.getUser().getOrgId(), mailIds);
    }

}
